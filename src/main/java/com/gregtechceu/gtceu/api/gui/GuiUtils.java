package com.gregtechceu.gtceu.api.gui;

/** Small helpers shared by LDLib recipe layouts. */
public final class GuiUtils {

    private GuiUtils() {}

    public static String[] createGrid(int amount, int rowSize, boolean output, char key) {
        if (amount <= 0 || rowSize <= 0) return new String[0];
        int rows = (int) Math.ceil((float) amount / rowSize);
        String[] grid = new String[rows];
        for (int row = 0; row < rows; row++) {
            StringBuilder line = new StringBuilder();
            for (int column = 0; column < rowSize; column++) {
                boolean occupied = row * rowSize + column < amount;
                if (output) {
                    if (occupied) line.insert(0, key);
                    else line.insert(0, ' ');
                } else {
                    line.append(occupied ? key : ' ');
                }
            }
            grid[row] = line.toString();
        }
        return grid;
    }
}
