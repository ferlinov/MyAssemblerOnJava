import java.io.IOException;
import java.io.PrintWriter;

/**
 * Hack assembler (Nand2Tetris) — orchestrator with a two-pass implementation.
 *
 * Opens the input .asm file and prepares it for processing. Creates the
 * symbol table pre-loaded with all predefined symbols.
 *
 * Pass 1: reads the file line by line, focusing only on labels; every label
 * found is added to the symbol table with its ROM address.
 *
 * Pass 2: while there are lines to process, gets the next instruction and
 * analyses it via the Parser. A symbol not yet in the table is a variable
 * and gets added (allocated from RAM[16] upward). Symbols are then resolved
 * to their binary values, and every instruction is written as a 16-bit
 * binary string to the output .hack file.
 */
public class HackAssembler {

    /** First RAM address available for user variables. */
    private static final int VARIABLE_BASE = 16;

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Usage: java HackAssembler <file.asm>");
            System.exit(1);
        }
        String inputFile = args[0];
        String outputFile = inputFile.replaceFirst("\\.asm$", "") + ".hack";

        try {
            assemble(inputFile, outputFile);
        } catch (IOException e) {
            System.err.println("I/O error: " + e.getMessage());
            System.exit(1);
        } catch (IllegalArgumentException e) {
            System.err.println(inputFile + ": " + e.getMessage());
            System.exit(1);
        }
    }

    public static void assemble(String inputFile, String outputFile) throws IOException {
        // Symbol table pre-loaded with all predefined symbols (R0-R15,
        // SP, LCL, ARG, THIS, THAT, SCREEN, KBD) by its constructor.
        SymbolTable symbolTable = new SymbolTable();
        Code code = new Code();

        // Pass 1: collect labels only. Labels refer to the address of the
        // next instruction, so they are added without advancing the counter.
        Parser firstPass = new Parser(inputFile);
        int romAddress = 0;
        while (firstPass.hasMoreCommands()) {
            firstPass.advance();
            if (firstPass.commandType() == Parser.CommandType.L_COMMAND) {
                String label = firstPass.symbol();
                if (!symbolTable.contains(label)) {
                    symbolTable.addEntry(label, romAddress);
                }
            } else {
                romAddress++;
            }
        }

        // Pass 2: resolve symbols and emit 16-bit machine code.
        Parser secondPass = new Parser(inputFile);
        int nextVariableAddress = VARIABLE_BASE;
        try (PrintWriter out = new PrintWriter(outputFile)) {
            while (secondPass.hasMoreCommands()) {
                secondPass.advance();
                String binary;
                switch (secondPass.commandType()) {
                    case A_COMMAND -> {
                        String symbol = secondPass.symbol();
                        int address;
                        if (Character.isDigit(symbol.charAt(0))) {
                            // Numeric constant, e.g. @100
                            address = Integer.parseInt(symbol);
                        } else {
                            // Symbol: built-in/label, or a new variable
                            if (!symbolTable.contains(symbol)) {
                                symbolTable.addEntry(symbol, nextVariableAddress++);
                            }
                            address = symbolTable.getAddress(symbol);
                        }
                        if (address < 0 || address > 0x7FFF) {
                            throw new IllegalArgumentException(
                                    "line " + secondPass.line()
                                            + ": A-instruction address out of 0..32767 range: " + address);
                        }
                        binary = toBinary16(address);
                    }
                    case C_COMMAND -> {
                        binary = "111"
                                + code.comp(secondPass.comp())
                                + code.dest(secondPass.dest())
                                + code.jump(secondPass.jump());
                    }
                    default -> {
                        // L-instructions generate no code in pass 2
                        continue;
                    }
                }
                out.println(binary);
            }
        }
    }

    /** Returns the value as a 16-character binary string. */
    private static String toBinary16(int value) {
        return String.format("%16s", Integer.toBinaryString(value)).replace(' ', '0');
    }
}
