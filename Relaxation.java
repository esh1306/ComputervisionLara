import java.io.IOException;

public class Relaxation {

    public static void main(String[] args) {
        try{
            //////////////////////////////////////////////////////////////////////////////
            /// inputs and validating said inputs
            validateArguments(args);
            double density = parseDensity(args[3]);
            int stopAt = parseStopAt(args);

            System.out.println("loading image");
            ImageReader reader = new ImageReader();
            Image image1 = reader.readHeader(args[0]);
            Image compactBrush = reader.readHeader(args[1]);
            Image elongatedBrush = reader.readHeader(args[2]);

            validateInputImage(image1);
            validateBrush(compactBrush, "Compact brush");
            validateBrush(elongatedBrush, "Elongated brush");
            /////////////////////////////////////////////////////////////////////////////

            int S= 5;
            int A=16;
            ImageViewer view = new ImageViewer();

            double[][] task1Output = null;
            double[][] task2Output = null;
            double[][] orientation = null;
            double[][][][] Task3CompactBrushSet = null;
            double[][][][] Task3ElongogatedBrushSet = null;
            double[][] task5Output = null;
            double[][] threshold = null;

            //Task1
            if (stopAt >= 1) {
            System.out.println("Task1 started");
            long t1 = System.currentTimeMillis();
            Task1 task1 = new Task1();
            task1Output = task1.computeSobelMagnitude(image1);
            view.displayMap(task1Output,"sobelMag.pgm");
            System.out.println("Task1 finished in " + (System.currentTimeMillis() - t1) + " ms");
            }

            //Task2
            if (stopAt >= 2) {
            System.out.println("Task2 started");
            long t2 = System.currentTimeMillis();
            Task2 task2 = new Task2();
            task2Output = task2.computeSobelOrientation(image1);
            view.displayMap(task2Output, "sobelDir.pgm");
            //converting to radians as completed course work over several weeks so switched without realising opps
            orientation = new double[image1.getHeight()][image1.getWidth()];
            for (int r = 0; r < image1.getHeight(); r++) {
                for (int c = 0; c < image1.getWidth(); c++) {
                    orientation[r][c] = task2Output[r][c] * 2 * Math.PI / 255 - Math.PI;
                }
            }
            System.out.println("Task2 finished in " + (System.currentTimeMillis() - t2) + " ms");
            }

            //task3
            if (stopAt >= 3) {
            System.out.println("Task3 started");
            long t3 = System.currentTimeMillis();
            Task3 task3 = new Task3();
            Task3CompactBrushSet = task3.createBrushSet(compactBrush, S, A);
            Task3ElongogatedBrushSet = task3.createBrushSet(elongatedBrush, S, A);
            // required output: elongated brush at 5 sizes x 16 angles, no windows
            view.displayBrushSet(Task3ElongogatedBrushSet);
            System.out.println("Task3 finished in " + (System.currentTimeMillis() - t3) + " ms");
            }

             //task 4
            if (stopAt >= 4) {
            System.out.println("Task4 started");
            long t4 = System.currentTimeMillis();
            Task4 task4 = new Task4();
            double [][][] layers = new double[S][image1.getHeight()][image1.getWidth()];
            double[][][] task4create = task4.paintImage(image1, task1Output, orientation, Task3ElongogatedBrushSet,density,layers);
            view.displayCanvas(task4create, "result.ppm");
            System.out.println("Task4 finished in " + (System.currentTimeMillis() - t4) + " ms");
            }

            //TASK 5
            if (stopAt >= 5) {
            System.out.println("Task5 started");
            long t5 = System.currentTimeMillis();
            Task5 task5 = new Task5();
            task5Output = task5.computeMultiScaleDoG(image1);
            view.displayMap(task5Output, "DoG.pgm");
            threshold = task5.thresholdMap(task5Output, 64);
            view.displayMap(threshold, "DoGthresh.pgm");
            System.out.println("Task5 finished in " + (System.currentTimeMillis() - t5) + " ms");
            }

            //task 6
            if (stopAt >= 6) {
            System.out.println("Task6 started");
            long t6 = System.currentTimeMillis();
            Task6 task6 = new Task6();
            double[][][] task6create = task6.compressElonPainting(image1, task1Output, orientation, Task3CompactBrushSet, Task3ElongogatedBrushSet,density,threshold);
            view.displayCanvas(task6create, "result.ppm");
            System.out.println("Task6 finished in " + (System.currentTimeMillis() - t6) + " ms");
            }

            //task 7
            if (stopAt >= 7) {
            try {
            System.out.println("Task7 started");
            long t7 = System.currentTimeMillis();
            Task7 task7 = new Task7();
            double[][][] task7Output = task7.customSLIC(image1, task1Output, Task3ElongogatedBrushSet, orientation, density);
            view.displayCanvas(task7Output, "result-extended.ppm");
            System.out.println("Task7 finished in " + (System.currentTimeMillis() - t7) + " ms");
            } catch (Exception e) {
                System.out.println("Task7 failed: " + e.getMessage());
                e.printStackTrace();
            }
            }

            // Save result
         } catch (IOException e){
            System.out.println("couldnt read image: " + e.getMessage());
        }
        System.out.println("Finished");
    }

    ////////////////////////////////////////////////////////
    /// validation

    private static double parseDensity(String value) {
        final double density;
        try {
            density = Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Density must be a number; received: " + value);
        }
        if (!Double.isFinite(density) || density <= 0) {
            throw new IllegalArgumentException("Density must be finite and greater than 0.");
        }
        return density;
    }

    private static int parseStopAt(String[] args) {
        if (args.length < 5) {
            return 7;
        }
        final int stopAt;
        try {
            stopAt = Integer.parseInt(args[4]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Optional 5th argument N must be an integer 1-7; received: " + args[4]);
        }
        if (stopAt < 1 || stopAt > 7) {
            throw new IllegalArgumentException("Optional 5th argument N must be 1-7; received: " + args[4]);
        }
        return stopAt;
    }

    private static void validateImage(Image image, String label) {
        if (image == null) {
            throw new IllegalArgumentException(label + " could not be loaded.");
        }
        if (image.getWidth() <= 0 || image.getHeight() <= 0) {
            throw new IllegalArgumentException(label + " must have positive width and height.");
        }
        if (image.getMaxValue() <= 0 || image.getMaxValue() > 255) {
            throw new IllegalArgumentException(label + " must have a max value from 1 to 255.");
        }
    }

    private static boolean isPGM(Image image) {
        boolean valid = image.isGrey() && ("P2".equals(image.getFileType()) ||"P5".equals(image.getFileType()));
        return valid;
    }

    private static boolean isPPM(Image image) {
        boolean valid = image.isColor() && ("P3".equals(image.getFileType()) || "P6".equals(image.getFileType()));
        return valid;
    }

    private static void validateInputImage(Image image) {
        validateImage(image, "Output image");
        if (!isPPM(image)) {
            throw new IllegalArgumentException("The output image must be a PPM image (P3 or P6).");
        }
        if (image.getWidth() > 1500 || image.getHeight() > 1500) {
            throw new IllegalArgumentException("The output image must be no larger than 1500 × 1500.");
        }
    }

    private static void validateBrush(Image brush, String label) {
        validateImage(brush, label);
        if (!isPGM(brush)) {
            throw new IllegalArgumentException(label + " must be a PGM image (P2 or P5).");
        }
        if (brush.getWidth() > 500 || brush.getHeight() > 500) {
            throw new IllegalArgumentException(label + " must be no larger than 500 × 500.");
        }
        if (brush.getWidth() != brush.getHeight()) {
            throw new IllegalArgumentException(label + " must be square.");
        }

        double[][] pixels = brush.getGreyPixels();
        boolean hasBrushPixel = false;
        for (double[] row : pixels) {
            for (double pixel : row) {
                if (pixel == 0) {
                    hasBrushPixel = true;
                } else if (pixel != brush.getMaxValue()) {
                    throw new IllegalArgumentException(
                            label + " must contain only black brush pixels (0) "
                            + "and white background pixels ("
                            + brush.getMaxValue() + ").");
                }
            }
        }

        if (!hasBrushPixel) {
            throw new IllegalArgumentException(label + " contains no black brush pixels.");
        }
    }

    private static void validateArguments(String[] args) {
        if (args.length != 4 && args.length != 5) {
            throw new IllegalArgumentException("Usage: java Relaxation <input.ppm> <compact-brush.pgm> "
                    + "<elongated-brush.pgm> <density> [N]");
        }
    }


}
