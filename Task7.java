import java.util.Random;

///Simple Linear Itterative CLustering (super pixel algorithm)
///to determin stroke location 
/// average colour per superpixel
/// invert the average colour


/* Task 7 (20% weight): In addition to generating the above outputs according to the basic
version of the coursework, extend the above stroke-based rendering scheme. There are many
possibilities, some examples are shown below. Note that for full marks a non trivial extension
needs to be provided.
 Consider different strategies for determining the placement of strokes.
 Use a weighted brush that applies semi-transparent strokes.
 Deal with unpainted areas of the canvas. */

public class Task7 {

   public double[][][] customSLIC(Image img, double[][] edgeMagnitude, double[][][][] brushSet, double[][] edgeOrientation){
        return customSLIC(img, edgeMagnitude, brushSet, edgeOrientation, 0.01);
   }

   public double[][][] customSLIC(Image img, double[][] edgeMagnitude, double[][][][] brushSet, double[][] edgeOrientation, double density){
        if(img.getColorPixels() == null){
            throw new IllegalArgumentException("Task7: need a coloured image to run this one");
        }

        int desiredSuperPixels = 200;
        int iterations = 8;
        double compactness = 15.0;
        double[][] centers = createCentres(img, desiredSuperPixels);
        int PixelCount = img.getHeight()*img.getWidth();
        int spacing = Math.max(1, (int) Math.sqrt(PixelCount/(double) centers.length));

        
        //move centers away from strong gradients
        //keep windows small to prevent centres moving to 1 pixel
        centers = moveCentresLowGradient(centers, edgeMagnitude, 3, img);
        double[][][] lab = rgbToLabImage(img);
        double[][] centersLab = initCenterLab(centers, lab);
        int[][] labels = null;
        //SLIC itteration
        for(int i = 0; i<iterations; i++){
            labels = buildSuperPixelMap(lab, centersLab, spacing, compactness);
            centersLab = updateCentres(lab, labels, centersLab);
        }
        for(int k = 0; k < centers.length && k < centersLab.length; k++){
            centers[k][0] = centersLab[k][0];
            centers[k][1] = centersLab[k][1];
        }
        
        double[][][] canvas = new double[3][img.getHeight()][img.getWidth()];
        double[][] layer = new double[img.getHeight()][img.getWidth()];
        
        Task4 task4 = new Task4();
        int A = brushSet[0].length;
        int S = brushSet.length;
        int[][] sizeMap = task4.buildSizeIndexMap(edgeMagnitude, S);

        for(int supPixel = 0; supPixel < centers.length; supPixel++){
            int centreRow = (int) Math.round(centers[supPixel][0]);
            int centreCol = (int) Math.round(centers[supPixel][1]);
            if(centreRow < 0 || centreRow >= img.getHeight() || centreCol < 0 || centreCol >= img.getWidth()){
                continue;
            }
            int orientation = task4.orientationIndex(edgeOrientation[centreRow][centreCol], A);
            //keep indicies within brush-setbounds
            orientation = clamp(orientation, 0, A-1);
            int brushSize = clamp(sizeMap[centreRow][centreCol], 0, S-1);
            double[][] brush = brushSet[brushSize][orientation];
            double[] colour = averageColourForSuperPixel(img, labels, supPixel);
            colour = alternateColourForSuperPixel(colour);
            drawstroke(canvas, layer, brush, centreRow, centreCol, colour);
        }

        // second pass: Task 4 density sampling so each superpixel is covered
        double[][] invertedColour = new double[centers.length][];
        for(int k = 0; k < centers.length; k++){
            invertedColour[k] = alternateColourForSuperPixel(averageColourForSuperPixel(img, labels, k));
        }
        Random rand = new Random();
        int height = img.getHeight();
        int width = img.getWidth();
        for(int size = 0; size < S; size++){
            int N = (int) (PixelCount * density * Math.pow(2, size));
            for(int stroke = 0; stroke < N; stroke++){
                int row = rand.nextInt(height);
                int col = rand.nextInt(width);
                if(sizeMap[row][col] != size){
                    continue;
                }
                int k = labels[row][col];
                if(k < 0 || k >= invertedColour.length){
                    continue;
                }
                int orientation = task4.orientationIndex(edgeOrientation[row][col], A);
                orientation = clamp(orientation, 0, A-1);
                drawstroke(canvas, layer, brushSet[size][orientation], row, col, invertedColour[k]);
            }
        }
        return canvas;
    }



        /* double[][][] output = new double[3][labels.length][labels[0].length];
        for(int supPixel=0; supPixel<centers.length;supPixel++){
            double[] colour = averageColourForSuperPixel(img, labels, supPixel);
            colour = alternateColourForSuperPixel(colour);
            //for each superpixel paint all the colours belonging to that pixel
        
            for(int row = 0; row < labels.length; row++){
                for(int col = 0; col < labels[0].length; col++){
                    if(labels[row][col] == supPixel){
                        output[0][row][col] = colour[0];
                        output[1][row][col] = colour[1];
                        output[2][row][col] = colour[2];

                    }
                    //output[row][col] = labels[row][col] * 255.0 / (centers.length);
                }
            }
        } */
        
        
    ////////////////////////////////////////////////////////////////////////////////
    /// building a SLIC function
    public double[][] createCentres(Image img, int desiredSuperPixels){
            //creates center evenly accross the image 
            //no clustering initals guesses
            double[][] centres = new double[desiredSuperPixels][2];
            int height = img.getHeight();
            int width = img.getWidth();
            //calculate how many super pixels
            int noPixelsPerSuperpixel = Math.max(((height*width)/desiredSuperPixels), 1);
            //SLIC uses spacing not squares-this bit is tourchering me
            int spacing =(int) Math.sqrt(noPixelsPerSuperpixel);
            int centreCount = 0;
            int centreRow = spacing/2;
            while(centreRow < height){
                int centreColumn = spacing/2;
                while(centreColumn < width){
                    if(centreCount>=desiredSuperPixels){
                        break;
                    }
                    centres[centreCount][0] = centreRow;
                    centres[centreCount][1] = centreColumn;
                    centreCount++;
                    centreColumn = centreColumn + spacing;
                }
                centreRow = centreRow + spacing;
            }
            return centres;
        }
    public int[] getNieghbourhood(double[] centre, int windowsize, int width, int height){
            //finds the nightbourhood coordinates that need to be searched
            //returns the 4 corners of these coordinates for future dumb calculations
            Task1 task1 = new Task1();
            int radius = windowsize/2;
            int centreRow = (int) centre[0];
            int centreColumn = (int) centre[1];
            int rowStart = task1.clamp(centreRow-radius, height-1);
            int rowEnd = task1.clamp(centreRow+radius, height-1);
            int columnStart = task1.clamp(centreColumn-radius, width-1);
            int columnEnd = task1.clamp(centreColumn+radius, width-1);
            int[] neighbourhood = new int[4];
            neighbourhood[0]= rowStart;
            neighbourhood[1]=rowEnd;
            neighbourhood[2]=columnStart;
            neighbourhood[3]=columnEnd;
            return neighbourhood;
        }
    public int[] findLowestGradient(int[] neighbourhood, double[][]edgeMagnitudeMap){
            //helper function finds the minimum magnitude
            //returns the coordinates of the lowest gradient
            int bestRow = neighbourhood[0];//toprow
            int bestCol = neighbourhood[2];//
            int[] output = new int[2];
            double lowest = edgeMagnitudeMap[bestRow][bestCol];
            for(int row = neighbourhood[0]; row <= neighbourhood[1]; row++){
                for(int column = neighbourhood[2]; column <= neighbourhood[3]; column++){
                    if(edgeMagnitudeMap[row][column] < lowest){
                        lowest = edgeMagnitudeMap[row][column];
                        bestRow = row;
                        bestCol = column;
                    }
                }
            }  
            output[0] = bestRow;
            output[1] = bestCol;
            return output; 
        }
    public double[][] moveCentresLowGradient(double[][] centres, double[][] edgeMagnitude, int windowSize, Image img){
            //each centre searches winside itself to find the pixel with the lowest gradient
            //moves the cenre pixel to the lowest gradient
            //note for futre me window size make it the spacing thingy but it can just be 5 if you want 
            for(int item =0; item < centres.length; item++){
                int[]neighbourhood = getNieghbourhood(centres[item], windowSize, img.getWidth(), img.getHeight());
                int[] bestPixel = findLowestGradient(neighbourhood, edgeMagnitude);
                centres[item][0]=bestPixel[0];
                centres[item][1]=bestPixel[1];
            }
            return centres;
        }

    public int clamp(int value, int min, int max){
            if(value < min){
                return min;
            }
            if(value > max){
                return max;
            }
            return value;
        }

    public double[][][] rgbToLabImage(Image img){
        double[][][] rgb = img.getColorPixels();
        int height = rgb[0].length;
        int width = rgb[0][0].length;
        double[][][] lab = new double[3][height][width];
        for(int row = 0; row < height; row++){
            for(int col = 0; col < width; col++){
                double[] labPix = rgbToLabPixel(rgb[0][row][col], rgb[1][row][col], rgb[2][row][col]);
                lab[0][row][col] = labPix[0];
                lab[1][row][col] = labPix[1];
                lab[2][row][col] = labPix[2];
            }
        }
        return lab;
    }

    public double[] rgbToLabPixel(double r, double g, double b){
        double R = srgbToLinear(r / 255.0);
        double G = srgbToLinear(g / 255.0);
        double B = srgbToLinear(b / 255.0);
        double X = (R * 0.4124564 + G * 0.3575761 + B * 0.1804375) / 0.95047;
        double Y = (R * 0.2126729 + G * 0.7151522 + B * 0.0721750) / 1.00000;
        double Z = (R * 0.0193339 + G * 0.1191920 + B * 0.9503041) / 1.08883;
        double fx = labF(X);
        double fy = labF(Y);
        double fz = labF(Z);
        double[] lab = new double[3];
        lab[0] = 116.0 * fy - 16.0;
        lab[1] = 500.0 * (fx - fy);
        lab[2] = 200.0 * (fy - fz);
        return lab;
    }

    private double srgbToLinear(double c){
        if(c <= 0.04045){
            return c / 12.92;
        }
        return Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private double labF(double t){
        if(t > 0.008856){
            return Math.cbrt(t);
        }
        return (7.787 * t) + (16.0 / 116.0);
    }

    public double[][] initCenterLab(double[][] xy, double[][][] lab){
        int height = lab[0].length;
        int width = lab[0][0].length;
        double[][] centers = new double[xy.length][5];
        for(int k = 0; k < xy.length; k++){
            int row = (int) Math.round(xy[k][0]);
            int col = (int) Math.round(xy[k][1]);
            if(row < 0) row = 0;
            if(row > height - 1) row = height - 1;
            if(col < 0) col = 0;
            if(col > width - 1) col = width - 1;
            centers[k][0] = row;
            centers[k][1] = col;
            centers[k][2] = lab[0][row][col];
            centers[k][3] = lab[1][row][col];
            centers[k][4] = lab[2][row][col];
        }
        return centers;
    }

    public int[][] buildSuperPixelMap(double[][][] lab, double[][] centers, int spacing, double compactness){
            //assign each pixel in a 2S window using D^2 = d_lab^2 + (m/S)^2 d_xy^2
            int height = lab[0].length;
            int width = lab[0][0].length;
            int[][] labels = new int[height][width];
            double[][] distances = new double[height][width];
            for(int row = 0; row < height; row++){
                for(int column = 0; column < width; column++){
                    distances[row][column] = Double.MAX_VALUE;
                    labels[row][column] = -1;
                }
            }
            double mOverS = compactness / (double) spacing;
            double mOverS2 = mOverS * mOverS;
            int window = spacing; // 2S x 2S search window
            for(int k = 0; k < centers.length; k++){
                int centreRow = (int) Math.round(centers[k][0]);
                int centreCol = (int) Math.round(centers[k][1]);
                int rowStart = Math.max(0, centreRow - window);
                int rowEnd = Math.min(height - 1, centreRow + window);
                int colStart = Math.max(0, centreCol - window);
                int colEnd = Math.min(width - 1, centreCol + window);
                for(int row = rowStart; row <= rowEnd; row++){
                    for(int column = colStart; column <= colEnd; column++){
                        double dL = lab[0][row][column] - centers[k][2];
                        double dA = lab[1][row][column] - centers[k][3];
                        double dB = lab[2][row][column] - centers[k][4];
                        double dLab2 = (dL * dL) + (dA * dA) + (dB * dB);
                        double dy = row - centers[k][0];
                        double dx = column - centers[k][1];
                        double dxy2 = (dx * dx) + (dy * dy);
                        double D2 = dLab2 + mOverS2 * dxy2;
                        if(D2 < distances[row][column]){
                            distances[row][column] = D2;
                            labels[row][column] = k;
                        }
                    }
                }
            }
            return labels;
        }

    public double[][] updateCentres(double[][][] lab, int[][] labels, double[][] centers){
        int K = centers.length;
        double[] rowSum = new double[K];
        double[] colSum = new double[K];
        double[] lSum = new double[K];
        double[] aSum = new double[K];
        double[] bSum = new double[K];
        double[] count = new double[K];
        for(int row = 0; row < labels.length; row++){
            for(int column = 0; column < labels[0].length; column++){
                int k = labels[row][column];
                if(k < 0){
                    continue;
                }
                rowSum[k] += row;
                colSum[k] += column;
                lSum[k] += lab[0][row][column];
                aSum[k] += lab[1][row][column];
                bSum[k] += lab[2][row][column];
                count[k] += 1;
            }
        }
        for(int k = 0; k < K; k++){
            if(count[k] > 0){
                centers[k][0] = rowSum[k] / count[k];
                centers[k][1] = colSum[k] / count[k];
                centers[k][2] = lSum[k] / count[k];
                centers[k][3] = aSum[k] / count[k];
                centers[k][4] = bSum[k] / count[k];
            }
        }
        return centers;
    }

    public int[][] buildSuperPixelMap(Image img, double[][] centres){
            //for every pixel determin which centre is it closes to 
            //store in labels[row][column]
            int width = img.getWidth();
            int height = img.getHeight();
            int[][]labels = new int[height][width];
            for(int row =0; row < height; row++){
                for(int column = 0; column < width; column++){
                    int bestCentre = 0;
                    double bestDist = Double.MAX_VALUE;
                    for(int cent =0; cent < centres.length; cent++){
                        //compute distance
                        double centreRow = centres[cent][0];
                        double centreCol = centres[cent][1];
                        //pythagoras theroms :) you can never escape mwahahahahahahahahahah
                        double disntance = Math.sqrt(((row-centreRow)*(row-centreRow))+((column-centreCol)*(column-centreCol)));
                        if(disntance < bestDist){
                            bestDist = disntance;
                            bestCentre = cent;                       
                    }
                }
                labels[row][column] = bestCentre;
            }
        }
        return  labels;
    }
    public double[][] updateCentres(Image img, int[][] labels, int desiredSuperPixels){
        //moves each centre to the mean position
        //of the pixels assigned to it
        //basically since i now have a super pixel map that is full of numbers saying 1 super pixel owns this im not trying to fins the centre of this new map again
        //yay
        //labels[row][column] tell me which pixel belongs to superpixel 7
        double[][] centres = new double[desiredSuperPixels][2];
        double[] rowSum = new double[desiredSuperPixels];
        double[] colSum = new double[desiredSuperPixels]; 
        double[] count =  new double[desiredSuperPixels];
        for(int row =0; row < labels.length; row++){
            for(int column = 0; column < labels[0].length; column++){
                //super pixel 7 owns pixel (100, 200)
                int superPixel = labels[row][column];
                rowSum[superPixel] += row;
                colSum[superPixel] += column;
                count[superPixel] += 1; // how many times the number 7 shows in the array
            }
        }
        for(int pixels =0; pixels < desiredSuperPixels; pixels++){
            if(count[pixels] > 0){
                double meanRow = rowSum[pixels]/count[pixels];
                double meanCol = colSum[pixels]/count[pixels];
                centres[pixels][0] = meanRow;
                centres[pixels][1] = meanCol;
            }
        }
        return centres;
    }

    //////////////////////////////////////////////////////////////////////////////
    /// messing around with the paint colour

    public double[] averageColourForSuperPixel(Image img, int[][] labels, int superPixels){
        //helper function that loops through all the pixels and returns the red green and blue
        double[] colour = new double[3];
        Task1 task1 = new Task1();
        int averageRed = 0;
        int averageGreen = 0;
        int averageBlue = 0;
        if(img.getGreyPixels()== null){
            if(img.getColorPixels()==null){
                //makes sure there actually is an image to process
            throw new IllegalArgumentException("Task7: Image has no pixel data");
            }
            double [][][] colourPixels = img.getColorPixels();
            int sumRed = 0;
            int sumGreen = 0;
            int sumBlue = 0;
            int count = 0;
            for(int row =0; row < colourPixels[0].length; row++){
                for(int column = 0; column < colourPixels[0][0].length; column++){
                    //check if the pixel is a superpixel
                    if(labels[row][column] == superPixels){
                        //then find the average colour
                        sumRed += colourPixels[0][row][column];
                        sumGreen += colourPixels[1][row][column];
                        sumBlue += colourPixels[2][row][column];
                        count +=1;
                    }
                }
            }
            if(count>0){
                averageRed = task1.clamp(sumRed/count, 255);
                averageGreen = task1.clamp(sumGreen/count, 255);
                averageBlue = task1.clamp(sumBlue/count, 255);
            }
        }
        colour[0]=averageRed;
        colour[1]=averageGreen;
        colour[2]=averageBlue;
        return colour;
    }

    public double[] alternateColourForSuperPixel(double[] averageColours){
        //finds the colour on the other side of the colour wheel
        double inverseColou[] = new double[3];
        inverseColou[0] = 255- averageColours[0];
        inverseColou[1] = 255- averageColours[1];
        inverseColou[2] = 255- averageColours[2];
        return inverseColou;
    }


    public static void drawstroke(double[][][] canvas, double[][] layer, double[][] brush, int RandomcentreRow, int RandomcentreCol, double[] colour){

        //function that puts the colour on the canvas
        //works out top left corner of the brush on the canvas
        double topcordinate = RandomcentreRow - brush.length/2;
        double leftcordinate = RandomcentreCol - brush[0].length/2;
        //looping over every pixel in brush and paints it onto the canvas
        for(int row =0; row < brush.length; row++){
            for(int column = 0; column < brush[0].length; column++){
                if (brush[row][column] <= 0){// HMMMMMMM THIS WARNING HAS TO BE HERE AGAIN 0 = BACKGROUND LEEVE THE ==
                    int NewRow = (int)topcordinate +row;
                    int NewCol = (int)leftcordinate+column;
                    //need to add check in that it is in the image boundaries
                    if(NewRow <0 || NewRow >= canvas[0].length || NewCol <0|| NewCol>= canvas[0][0].length){
                        continue;
                    }
                    if (brush[row][column]==0){// 0= brush pixel was there
                        canvas[0][NewRow][NewCol]= colour[0];
                        canvas[1][NewRow][NewCol]= colour[1];
                        canvas[2][NewRow][NewCol]= colour[2];
                        layer[NewRow][NewCol]= 255;
                    }
                }
            }
        }
    }
}
