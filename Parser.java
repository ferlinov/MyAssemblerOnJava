import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Parser for the Hack assembly language.
 *
 * Reads the input .asm file, strips comments and whitespace, and gives
 * sequential access to the instructions. Each instruction is classified
 * as A_COMMAND (@value), C_COMMAND (dest=comp;jump) or L_COMMAND ((LABEL)).
 */
public class Parser {

    public enum CommandType { A_COMMAND, C_COMMAND, L_COMMAND }

    /** A single source line that survived comment/blank stripping. */
    private static class Entry {
        final String text;
        final int line; // 1-based source line number, for diagnostics

        Entry(String text, int line) {
            this.text = text;
            this.line = line;
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private int pos = -1;
    private CommandType currentType;
    private String currentText;
    private int currentLine;

    /** Loads the .asm file, removing comments, blank lines and whitespace. */
    public Parser(String inputFile) throws IOException {
        List<String> lines = Files.readAllLines(Path.of(inputFile));
        for (int i = 0; i < lines.size(); i++) {
            // Strip inline comments; Hack has no block comments
            String line = lines.get(i);
            int comment = line.indexOf("//");
            if (comment >= 0) {
                line = line.substring(0, comment);
            }
            // The parser removes all white space, so "( LOOP )" is "(LOOP)"
            line = line.replaceAll("\\s+", "");
            if (!line.isEmpty()) {
                entries.add(new Entry(line, i + 1));
            }
        }
    }

    /** Returns true while there are more instructions to process. */
    public boolean hasMoreCommands() {
        return pos + 1 < entries.size();
    }

    /** Reads the next instruction and makes it the current one. */
    public void advance() {
        Entry entry = entries.get(++pos);
        currentText = entry.text;
        currentLine = entry.line;
        if (currentText.startsWith("@")) {
            currentType = CommandType.A_COMMAND;
        } else if (currentText.startsWith("(")) {
            currentType = CommandType.L_COMMAND;
        } else {
            currentType = CommandType.C_COMMAND;
        }
    }

    /** Returns the type of the current instruction. */
    public CommandType commandType() {
        return currentType;
    }

    /** 1-based source line of the current instruction (for diagnostics). */
    public int line() {
        return currentLine;
    }

    /**
     * Returns the symbol of the current A- or L-instruction:
     * "@xxx" -> "xxx", "(xxx)" -> "xxx". Only valid for those types.
     */
    public String symbol() {
        if (currentType == CommandType.A_COMMAND) {
            return currentText.substring(1);
        }
        if (currentType == CommandType.L_COMMAND) {
            if (!currentText.endsWith(")")) {
                throw new IllegalArgumentException(
                        "line " + currentLine + ": malformed label, missing ')': " + currentText);
            }
            return currentText.substring(1, currentText.length() - 1);
        }
        throw new IllegalStateException("symbol() called on a C-instruction");
    }

    /**
     * Returns the dest part of the current C-instruction ("" if absent).
     * Only valid when commandType() == C_COMMAND.
     */
    public String dest() {
        int eq = currentText.indexOf('=');
        return eq >= 0 ? currentText.substring(0, eq) : "";
    }

    /**
     * Returns the comp part of the current C-instruction.
     * Only valid when commandType() == C_COMMAND.
     */
    public String comp() {
        String raw = currentText;
        int semicolon = raw.indexOf(';');
        if (semicolon >= 0) {
            raw = raw.substring(0, semicolon);
        }
        int eq = raw.indexOf('=');
        return eq >= 0 ? raw.substring(eq + 1) : raw;
    }

    /**
     * Returns the jump part of the current C-instruction ("" if absent).
     * Only valid when commandType() == C_COMMAND.
     */
    public String jump() {
        int semicolon = currentText.indexOf(';');
        return semicolon >= 0 ? currentText.substring(semicolon + 1) : "";
    }
}
