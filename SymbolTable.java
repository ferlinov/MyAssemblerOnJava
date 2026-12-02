import java.util.HashMap;
import java.util.Map;

/**
 * Symbol table for the Hack assembler.
 *
 * Manages the mapping between symbol names and memory addresses.
 * Pre-loaded with the Hack built-in symbols:
 *   R0-R15 -> 0-15, SP -> 0, LCL -> 1, ARG -> 2, THIS -> 3, THAT -> 4,
 *   SCREEN -> 0x4000 (16384), KBD -> 0x6000 (24576)
 *
 * User symbols share one namespace with the built-ins:
 * labels are resolved to ROM addresses in pass 1, variables are
 * allocated starting at RAM[16] in order of first use.
 */
public class SymbolTable {

    private final Map<String, Integer> table;

    public SymbolTable() {
        table = new HashMap<>();
        for (int i = 0; i <= 15; i++) {
            table.put("R" + i, i);
        }
        table.put("SP", 0);
        table.put("LCL", 1);
        table.put("ARG", 2);
        table.put("THIS", 3);
        table.put("THAT", 4);
        table.put("SCREEN", 0x4000);
        table.put("KBD", 0x6000);
    }

    /** Adds a symbol and its address to the table. */
    public void addEntry(String symbol, int address) {
        table.put(symbol, address);
    }

    /** Returns true if the table already contains the symbol. */
    public boolean contains(String symbol) {
        return table.containsKey(symbol);
    }

    /** Returns the address of a symbol. Throws if not found. */
    public int getAddress(String symbol) {
        Integer address = table.get(symbol);
        if (address == null) {
            throw new IllegalArgumentException("Unknown symbol: " + symbol);
        }
        return address;
    }
}
