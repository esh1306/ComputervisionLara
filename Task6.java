/* Task 6 (5% weight): Improved version of painting.
 Use versions of two brushes (rather than one), one brush will be more compact in shape
and the other more elongated.
 Use the thresholded multi-scale DoG image in Task 5 to select at each randomly gener-
ated positions in Task 4 the compact brush (respective elongated brush) for lower than
(respectively greater) threshold values.
 First render all the compact brush strokes (where appropriate) only (i.e. Tasks 1–5), then
in a second pass render the elongated brush strokes (where appropriate). In the second
pass increase all the densities by a factor of 2 compared to the first pass. */

import java.util.Random;

public class Task6 {
    public double[][][] compressElonPainting(Image img, double[][] edgeMagnitude, double[][] edgeOrientation, 
        double[][][][] compactbrushSet, double[][][][] elongogatedbrushSet, double density, double[][] threshold){
        Task4 task4 = new Task4();
        int height = img.getHeight();
        int width = img.getWidth();

        if(img.getGreyPixels() != null){
            img = task4.toColourImage(img);
        }
        if(img.getGreyPixels()== null & img.getColorPixels() ==null){
            throw new IllegalArgumentException("Task 4: there is no pixel data, this is impressive you have managed to get to this task and only find this out now something must have gone wrong earlier:)");
        }
        if (compactbrushSet.length != elongogatedbrushSet.length || compactbrushSet[0].length != elongogatedbrushSet[0].length) {
        throw new IllegalArgumentException(
                "Tak6:compact and elongated brush sets must have same number of sizes & orientations");
    }

        // setting up pre variables
        int totalPixels = height * width;
        int S = compactbrushSet.length;
        int A = compactbrushSet[0].length;
        int[][] sizeMap = task4.buildSizeIndexMap(edgeMagnitude, S);
        int[][][][] compactOffsets = Task4.precomputeBrushOffsets(compactbrushSet);
        int[][][][] elongOffsets = Task4.precomputeBrushOffsets(elongogatedbrushSet);

        //the canvases shall begin
        double[][][] canvas = new double[3][height][width];
        double[][][] compactLayer = new double[S][height][width];
        double[][][] elonLayer = new double[S][height][width];
        Random rand = new Random();

        //////////////////////////////////////////////////////
        //LOOP COMPACT BRUSH
        for(int size =0; size <S; size++){
            //how many random positions should i try for this brushsize
            double numRandomeStrokesForSize = totalPixels*density*Math.pow(2,size);
            int N = (int) numRandomeStrokesForSize;

            for(int stroke = 0; stroke <N; stroke++){
                int randomRow =rand.nextInt(height);
                int randomCol = rand.nextInt(width);

                if(sizeMap[randomRow][randomCol] != size || threshold[randomRow][randomCol]!= 0){
                    continue;
                }
                int orientation = task4.orientationIndex(edgeOrientation[randomRow][randomCol], A);
                double[][] brush = compactbrushSet[size][orientation];
                int[][] offsets = compactOffsets[size][orientation];
                double[] colour = task4.meanColour(img, brush, offsets, randomRow, randomCol);
                double benefiti = task4.strokeBenefit(img, canvas, brush, offsets, randomRow, randomCol, colour);
                if (benefiti>0){
                    drawstroke(canvas, brush, offsets, randomRow, randomCol, colour);
                    double grey = (colour[0] + colour[1] + colour[2])/3.0;
                    drawGreystroke(compactLayer[size], brush, offsets, randomRow, randomCol, grey);
                }
            }
        }

         //////////////////////////////////////////////////////
        //LOOP ELONGOGATED BRUSH
        for(int size =0; size <S; size++){
            //how many random positions should i try for this brushsize
            double numRandomeStrokesForSize = (totalPixels*density*Math.pow(2,size)*2);//twirce intensity
            int N = (int) numRandomeStrokesForSize;
            for(int stroke = 0; stroke <N; stroke++){
                int randomRow =rand.nextInt(height);
                int randomCol = rand.nextInt(width);

                if(sizeMap[randomRow][randomCol] != size||threshold[randomRow][randomCol]!= 255){
                    continue;
                }
                int orientation = task4.orientationIndex(edgeOrientation[randomRow][randomCol], A);
                double[][] brush = elongogatedbrushSet[size][orientation];
                int[][] offsets = elongOffsets[size][orientation];
                double[] colour = task4.meanColour(img, brush, offsets, randomRow, randomCol);
                double benefiti = task4.strokeBenefit(img, canvas, brush, offsets, randomRow, randomCol, colour);
                if (benefiti>0){
                    drawstroke(canvas, brush, offsets, randomRow, randomCol, colour);
                    double grey = (colour[0] + colour[1] + colour[2])/3.0;
                    drawGreystroke(elonLayer[size], brush, offsets, randomRow, randomCol, grey);
                }
            }
        }
        //im displaying the images here i just want this finished
        ImageViewer view = new ImageViewer(); 
        for (int size = 0; size < S; size++) {
            System.out.println("size"+size);
            String compactString = "intermediate-compact-" + size + ".pgm";
            String elString = "intermediate-elongated-" + size + ".pgm";
            view.displayMap(compactLayer[size],compactString);
            view.displayMap(elonLayer[size], elString);
        }

        return canvas;
    }

    public static void drawstroke(double[][][] canvas, double[][] brush, int RandomcentreRow, int RandomcentreCol, double[] colour){
        drawstroke(canvas, brush, Task4.brushPixelOffsets(brush), RandomcentreRow, RandomcentreCol, colour);
    }

    public static void drawstroke(double[][][] canvas, double[][] brush, int[][] offsets, int RandomcentreRow, int RandomcentreCol, double[] colour){
        int topcordinate = RandomcentreRow - brush.length/2;
        int leftcordinate = RandomcentreCol - brush[0].length/2;
        for(int i = 0; i < offsets.length; i++){
            int NewRow = topcordinate + offsets[i][0];
            int NewCol = leftcordinate + offsets[i][1];
            if(NewRow <0 || NewRow >= canvas[0].length || NewCol <0|| NewCol>= canvas[0][0].length){
                continue;
            }
            canvas[0][NewRow][NewCol]= colour[0];
            canvas[1][NewRow][NewCol]= colour[1];
            canvas[2][NewRow][NewCol]= colour[2];
        }
    }
    public static void drawGreystroke(double[][] layer, double[][] brush, int RandomcentreRow, int RandomcentreCol, double grey){
        drawGreystroke(layer, brush, Task4.brushPixelOffsets(brush), RandomcentreRow, RandomcentreCol, grey);
    }

    public static void drawGreystroke(double[][] layer, double[][] brush, int[][] offsets, int RandomcentreRow, int RandomcentreCol, double grey){
        int topcordinate = RandomcentreRow - brush.length/2;
        int leftcordinate = RandomcentreCol - brush[0].length/2;
        for(int i = 0; i < offsets.length; i++){
            int imageRow = topcordinate + offsets[i][0];
            int imageCol = leftcordinate + offsets[i][1];
            if(imageRow >= 0 && imageRow < layer.length && imageCol >= 0 && imageCol < layer[0].length) {
                layer[imageRow][imageCol] = grey;
            }
        }
    }

    //////////////////////////////////////////////////////////////////////////////////////
    /// not needed anymore :(
    public double[][] elngogateBrush(double[][] brush){
        // stretches the brush out horizontally -
        //same brush size different sape
        int newwidth = brush[0].length*2;
        double[][] newBrush = new double[brush.length][newwidth];
        for(int row =0; row < brush.length; row++){
            for(int column = 0; column < newwidth; column++){
                int newCol = column/2;
                newBrush[row][column]=brush[row][newCol];
            }
        }
        return newBrush;
    }

    public double[][] compactBrush(double[][] brush){
        // stretches the brush out vertically |
        //same brush size different sape
        int newwidth = Math.max(1, brush[0].length/2);
        double[][] newBrush = new double[brush.length][newwidth];
        for(int row =0; row < brush.length; row++){
            for(int column = 0; column < newwidth; column++){
                int newCol = column*2;
                if(newCol>=brush[0].length){
                    newCol=brush[0].length-1;
                }
                newBrush[row][column]=brush[row][newCol];
            }
        }
        return newBrush;

    }
}
