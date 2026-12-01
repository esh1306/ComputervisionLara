/* Task 4 (20% weight): Paint (render) the strokes
 Start with an empty canvas (i.e. a black output image).
 Apply strokes to this canvas in a coarse to fine (i.e. large to small) brush order.
 For each brush size randomly generate N positions for the strokes in the image, where
N = P × D × 2i, P = number of pixels in image, D = density, i = 0 . . . S − 1 indicates
the sizes S/S, (S − 1)/S, . . . 1/S.
 At each position a brush will only be used if the edge magnitude corresponds to the correct
brush size. The size should be inversely related to edge magnitude, i.e. use the smallest
brush at the strongest edges, and the largest brush at the weakest edges
 Use the rotated version of the brush which is closest to the edge orientation at that point
in the image, i.e. the strokes should be aligned with the edges of the structures in the
image.
4
 For the brush at this position, check if adding that brush stroke makes the canvas more
similar to the input image
– the colour of the brush will be the mean RGB (red, green, blue) values in the input
image at the pixels specified by the brush stroke mask.
– measure dissimilarity as the summed absolute difference in RGB values of all corre-
sponding pixels in the input and output images.
 If the brush stroke in the previous step produces a benefit then draw it into the canvas. */

import java.util.Arrays;
import java.util.Random;

public class Task4 {

    public double[][][] paintImage(Image img, double[][] edgeMagnitude, double[][] edgeOrientation, double[][][][] brushSet, double density, double[][][] layers){
        //main fucntion for task 4
        //create canvas
        //for each brush: generate random positions, decide brush size appropriate, choose orientation, test stroke, paint stroke if good
        if(img.getGreyPixels() != null){
            img = toColourImage(img);
        }
        if(img.getGreyPixels()== null & img.getColorPixels() ==null){
            throw new IllegalArgumentException("Task 4: there is no pixel data, this is impressive you have managed to get to this task and only find this out now something must have gone wrong earlier:)");
        }
        int height = img.getHeight();
        int width = img.getWidth();
        // creating the blank canvas :)
        double[][][] canvas = new double[3][height][width];
        int totalPixels = height * width;
        int S = brushSet.length;
        int A = brushSet[0].length;
        int[][] sizeMap = buildSizeIndexMap(edgeMagnitude, S);
        int[][][][] brushOffsets = precomputeBrushOffsets(brushSet);
        Random rand = new Random();
        for(int size =0; size <S; size++){
            //how many random positions should i try for this brushsize
            double numRandomeStrokesForSize = totalPixels*density*Math.pow(2,size);
            int N = (int) numRandomeStrokesForSize;
            for(int stroke = 0; stroke <N; stroke++){
                int randomRow =rand.nextInt(height);
                int randomCol = rand.nextInt(width);
                if(sizeMap[randomRow][randomCol] != size){
                    continue;
                }
                int orientation = orientationIndex(edgeOrientation[randomRow][randomCol], A);
                double[][] brush = brushSet[size][orientation];
                int[][] offsets = brushOffsets[size][orientation];
                double[] colour = meanColour(img, brush, offsets, randomRow, randomCol);
                double benefiti = strokeBenefit(img, canvas, brush, offsets, randomRow, randomCol, colour);
                if (benefiti>0){
                    drawstroke(canvas, layers[size], brush, offsets, randomRow, randomCol, colour);
                }
            }
        }
        return canvas;
    }

    public Image toColourImage(Image img){
        //method for if it is a grey image aka pgm so creating a way to make it a ppm
        // cause i didn't think of that part when initially planning yaya so converting it
        // by creating a new image class and converting the grey image into a coloured image this way lol
        Image colour = new Image();
        int h = img.getHeight();
        int w = img.getWidth();
        colour.setFileType("P6");
        colour.setWidth(w);
        colour.setHeight(h);
        colour.setMaxValue(img.getMaxValue());
        //turning the double into colour yay
        double[][]grey = img.getGreyPixels();
        double[][][] colourPixels = new double[3][h][w];
        for (int channel = 0; channel < 3; channel++) {
            for (int height = 0; height < h; height++) {
                for (int width = 0; width < w; width++) {
                    colourPixels[channel][height][width] = grey[height][width];
                }
            }
        }
        colour.setColorPixels(colourPixels);
        return colour;
    }

    public double find98Percentile(double[][] values){
        //helper method to remove top 2 percentile of pixels
        // caps of certian VERY STRONG pixels so doesn't ruin the ratio for others
        // aka if something is stupidly intense or someone editied the pixel
        double [] flatten = new double[(values.length*values[0].length)];
        int index = 0;
        for(double[] row : values){
            for(double value:row){
                flatten[index++] = value;
            }
        }
        Arrays.sort(flatten);
        int percentileIndex = (int) (0.98* flatten.length-1);
        return flatten[percentileIndex];
    }

    public int[][] buildSizeIndexMap(double[][] mag, int S){
        //decides the brush size that should be used for every pixel
        //task 1 has a magnitude map that is what mag is 
        //converts each pixel edge strenght into brush size index
        //weakest edge get 0 index aka largest brush size and strongest edge get s-1 aka smallest brush size
        //need to find the max size before image gets too blurry
    
        double cap = find98Percentile(mag);
        if(cap<=0){
            cap =1.0;
        }
        //convert everything to a percentile
        int[][] brushsize = new int[mag.length][mag[0].length];
        for(int row =0; row < mag.length; row++){
            for(int column = 0; column < mag[0].length; column++){
                // turn it into a 0.something number i can times by the s number
                double normalise = Math.min(mag[row][column]/cap, 1.0);
                //convert percentage into brush index 0= largest s-1= smallest
                int saving = Math.min((int) (normalise*(S)), S-1);
                brushsize[row][column]= saving;
            }
        }
        return brushsize;
    }

    public int orientationIndex(double angle, int A){
        //turns edge angel into closest rotated brush index
        // stroke runs alongisde edge, but atan2 gives gradient which points across it 
        // also then add 90 degree or pi/2 in radians
        //wrap result into 0 to 2pi and divide by step 2pi/A
        //round it and take it mod A
        // also need to know which way the unrotated brush points in its file (horizontal, vertical diagonal)- vertical has extra offset
        // stroke runs alongside the edge: atan2 is the gradient, so add pi/2
        double tempAngle = angle + (Math.PI / 2);
        tempAngle = tempAngle % (2 * Math.PI);
        if (tempAngle < 0) {
            tempAngle += 2 * Math.PI;
        }
        double gapBetweenBrushes = (2 * Math.PI) / A;
        int orientation = Math.floorMod((int) Math.round(tempAngle / gapBetweenBrushes), A);
        return orientation;
        }

    public static int[][][][] precomputeBrushOffsets(double[][][][] brushSet){
        int S = brushSet.length;
        int A = brushSet[0].length;
        int[][][][] offsets = new int[S][A][][];
        for(int s = 0; s < S; s++){
            for(int a = 0; a < A; a++){
                offsets[s][a] = brushPixelOffsets(brushSet[s][a]);
            }
        }
        return offsets;
    }

    public static int[][] brushPixelOffsets(double[][] brush){
        // black (0) is the brush mark; skip white background
        int count = 0;
        for(int row = 0; row < brush.length; row++){
            for(int column = 0; column < brush[0].length; column++){
                if(brush[row][column] == 0){
                    count++;
                }
            }
        }
        int[][] offsets = new int[count][2];
        int i = 0;
        for(int row = 0; row < brush.length; row++){
            for(int column = 0; column < brush[0].length; column++){
                if(brush[row][column] == 0){
                    offsets[i][0] = row;
                    offsets[i][1] = column;
                    i++;
                }
            }
        }
        return offsets;
    }

    public double[] meanColour(Image img, double[][] brush, int centreRow, int centreCol){
        return meanColour(img, brush, brushPixelOffsets(brush), centreRow, centreCol);
    }

    public double[] meanColour(Image img, double[][] brush, int[][] offsets, int centreRow, int centreCol){
        //averages the RGB over the pixels where the brush mark is 0
        //0= brush 255= background
        //skip brush pixels that fall outside image when brush not in boundary
        //divide by number of pixels atually counted, not brush full area
        double[][][] colorPixels = img.getColorPixels();
        double redSum = 0;
        double greenSum = 0;
        double blueSum = 0;
        int count = 0;
        int topcordinate = centreRow - brush.length/2;
        int leftcordinate = centreCol - brush[0].length/2;
        for(int i = 0; i < offsets.length; i++){
            int NewRow = topcordinate + offsets[i][0];
            int NewCol = leftcordinate + offsets[i][1];
            if (NewRow < 0|| NewRow >= img.getHeight()|| NewCol <0 || NewCol >=img.getWidth()){
                //skip the pixel
            }
            else{
                redSum += colorPixels[0][NewRow][NewCol];
                greenSum += colorPixels[1][NewRow][NewCol];
                blueSum += colorPixels[2][NewRow][NewCol];
                count = count+1;
            }
        }
        double[] output = new double[3];
        if(count!= 0){
            output[0]= (double) redSum/count;
            output[1] = (double) greenSum/count;
            output[2] = (double) blueSum/count;
        }
        return output;        
    } 

    public double strokeBenefit(Image img, double[][][] canvas, double[][] brush, int centreRow, int centreCol, double[] colour){
        return strokeBenefit(img, canvas, brush, brushPixelOffsets(brush), centreRow, centreCol, colour);
    }

    public double strokeBenefit(Image img, double[][][] canvas, double[][] brush, int[][] offsets, int centreRow, int centreCol, double[] colour){
        //compares error before and after stroke if it is greater than 0 it helped
        //befor sum of input-canvas over all 3 rgb channels for brush pixels only
        //after sum of input-colour ouver same pixels
        //return before minus after
        //if the value is positive it meant the stroke helped
        //only brush pixels change hence not compairing the whole image - save computation time
        double[][][] colorPixels = img.getColorPixels();
        int topcordinate = centreRow - brush.length/2;
        int leftcordinate = centreCol - brush[0].length/2;
        double beforeError = 0.0;
        double afterError = 0.0;
        for(int i = 0; i < offsets.length; i++){
            int NewRow = topcordinate + offsets[i][0];
            int NewCol = leftcordinate + offsets[i][1];
            if (NewRow < 0|| NewRow >= img.getHeight()|| NewCol <0 || NewCol >=img.getWidth()){
                //skip the pixel
            }
            else{
                //target image pixel
                double Originalred = colorPixels[0][NewRow][NewCol];
                double Originalgreen = colorPixels[1][NewRow][NewCol];
                double Originalblue = colorPixels[2][NewRow][NewCol];

                //current canvas pixel
                double Newred = canvas[0][NewRow][NewCol];
                double Newgreen = canvas[1][NewRow][NewCol];
                double Newblue = canvas[2][NewRow][NewCol];

                //error before applying
                beforeError += Math.abs(Originalred-Newred);
                beforeError += Math.abs(Originalgreen-Newgreen);
                beforeError += Math.abs(Originalblue-Newblue);

                //error after applying
                afterError += Math.abs(Originalred-colour[0]);
                afterError += Math.abs(Originalgreen-colour[1]);
                afterError += Math.abs(Originalblue-colour[2]);
            }
        }
        return (double)(beforeError - afterError);
    } 

    public static void drawstroke(double[][][] canvas, double[][] layer, double[][] brush, int RandomcentreRow, int RandomcentreCol, double[] colour){
        drawstroke(canvas, layer, brush, brushPixelOffsets(brush), RandomcentreRow, RandomcentreCol, colour);
    }

    public static void drawstroke(double[][][] canvas, double[][] layer, double[][] brush, int[][] offsets, int RandomcentreRow, int RandomcentreCol, double[] colour){
        //function that puts the colour on the canvas
        //works out top left corner of the brush on the canvas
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
            layer[NewRow][NewCol]= 255;
        }
    }
}
