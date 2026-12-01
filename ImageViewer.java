import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Writes the coursework output images into the current working directory.
 * No GUI and no Java image-processing classes (the brief forbids both).
 */
public class ImageViewer {

    public void display(Image img, String title) {
        if (img.getGreyPixels() != null) {
            writePGM(img.getGreyPixels(), title, false);
        } else if (img.getColorPixels() != null) {
            writePPM(img.getColorPixels(), title);
        } else {
            System.out.println("where on earth is the pixel data?????!!!!!!");
        }
    }

    /** Writes a greyscale map as a PGM. If the values are not already 0-255, they are rescaled. */
    public void displayMap(double[][] map, String title) {
        writePGM(map, title, true);
    }

    /** Writes a colour canvas [channel][row][col] as a PPM. Values are treated as 0-255. */
    public void displayCanvas(double[][][] canvas, String title) {
        writePPM(canvas, title);
    }

    /** Writes the elongated (or given) brush set as brush-s-a.pgm in the current directory. */
    public void displayBrushSet(double[][][][] brushes) {
        for (int s = 0; s < brushes.length; s++) {
            for (int a = 0; a < brushes[s].length; a++) {
                // already 0 or 255; do not rescale
                writePGM(brushes[s][a], "brush-" + s + "-" + a + ".pgm", false);
            }
        }
    }

    public void displayBrushSetInOneImage(double[][][][] brushes, String title) {
        // optional debug collage — not a required output; still no window
        int maxH = 0;
        int maxW = 0;
        for (int s = 0; s < brushes.length; s++) {
            for (int a = 0; a < brushes[0].length; a++) {
                maxH = Math.max(maxH, brushes[s][a].length);
                maxW = Math.max(maxW, brushes[s][a][0].length);
            }
        }
        double[][] canvas = new double[brushes.length * maxH][brushes[0].length * maxW];
        for (int row = 0; row < canvas.length; row++) {
            for (int c = 0; c < canvas[0].length; c++) {
                canvas[row][c] = 255;
            }
        }
        for (int s = 0; s < brushes.length; s++) {
            for (int a = 0; a < brushes[0].length; a++) {
                double[][] brush = brushes[s][a];
                int offsetRow = s * maxH;
                int offsetCol = a * maxW;
                for (int row1 = 0; row1 < brush.length; row1++) {
                    for (int c = 0; c < brush[0].length; c++) {
                        canvas[offsetRow + row1][offsetCol + c] = brush[row1][c];
                    }
                }
            }
        }
        writePGM(canvas, title, false);
    }

    private String filename(String title, String defaultExt) {
        String name = title;
        String lower = name.toLowerCase();
        if (lower.endsWith(".pgm") || lower.endsWith(".ppm")) {
            return name;
        }
        return name + defaultExt;
    }

    private int clampByte(int v) {
        if (v < 0) return 0;
        if (v > 255) return 255;
        return v;
    }

    private void writePGM(double[][] map, String title, boolean rescaleTo255) {
        int height = map.length;
        int width = map[0].length;
        double max = 255.0;
        if (rescaleTo255) {
            max = 0;
            for (int row = 0; row < height; row++) {
                for (int column = 0; column < width; column++) {
                    if (map[row][column] > max) {
                        max = map[row][column];
                    }
                }
            }
            if (max == 0) max = 1;
        }
        String name = filename(title, ".pgm");
        try (DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(new FileOutputStream(name)))) {
            out.writeBytes("P5\n" + width + " " + height + "\n255\n");
            for (int row = 0; row < height; row++) {
                for (int column = 0; column < width; column++) {
                    out.writeByte(clampByte((int) Math.round(map[row][column] * 255.0 / max)));
                }
            }
            System.out.println("wrote " + name + " (" + width + "x" + height + ")");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void writePPM(double[][][] canvas, String title) {
        int height = canvas[0].length;
        int width = canvas[0][0].length;
        String name = filename(title, ".ppm");
        try (DataOutputStream out = new DataOutputStream(
                new BufferedOutputStream(new FileOutputStream(name)))) {
            out.writeBytes("P6\n" + width + " " + height + "\n255\n");
            for (int row = 0; row < height; row++) {
                for (int column = 0; column < width; column++) {
                    out.writeByte(clampByte((int) Math.round(canvas[0][row][column])));
                    out.writeByte(clampByte((int) Math.round(canvas[1][row][column])));
                    out.writeByte(clampByte((int) Math.round(canvas[2][row][column])));
                }
            }
            System.out.println("wrote " + name + " (" + width + "x" + height + ")");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
