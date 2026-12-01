/*Task 5 (15% weight): Compute the multi-scale difference of Gaussian.
 Compute the difference of Gaussian of the grayscale version of the input image at scales
σ = {1, 2, 4, 8}; at scale σi the DoG uses σi and 2σi.
 The multi-scale difference of Gaussian is the average of the four DoGs.
 Note: Use unsigned (absolute) difference of Gaussian values and scale the final multi-scale
DoG image to the range 0-255.
 Also, create a thresholded version of the above with the threshold set to 64.
 */
public class Task5 {
    public double[][] computeMultiScaleDoG(Image img){
        //main part that runs task5
        //reuse Task2 to make the greyscale
        // Compute the difference of Gaussian of the grayscale version of the input image at scales
        // σ = {1, 2, 4, 8}; at scale σi the DoG uses σi and 2σi.
        Task2 task2 = new Task2();
        Task1 task1 = new Task1();
        double[][] greyimg = task2.toGreyAverage(img);

        double[][] g1 = gaussianBlur(greyimg, 1);
        double[][] g2 = gaussianBlur(greyimg,2);
        double[][] g4 = gaussianBlur(greyimg, 4);
        double[][] g8 = gaussianBlur(greyimg, 8);
        double[][] g16 = gaussianBlur(greyimg, 16);

        double[][] dog1 = differenceOfGaussian(g1, g2);
        double[][] dog2 = differenceOfGaussian(g2, g4);
        double[][] dog3 = differenceOfGaussian(g4, g8);
        double[][] dog4 = differenceOfGaussian(g8, g16);

        double[][][] dogs = {dog1,dog2,dog3,dog4};
        double[][] output = averageMaps(dogs);
        output = task1.rescaleTo255(output);
        return output;
    }
    public double[] makeGaussianKernel(double sigma){
        //the 1D kernal has a radius of ceil(3*sigma) 
        //therfore length of 2*radius+1
        // each entry point is exp(-x^2/(2*theta^2)) fofor x from positive to negative radius
        //then divide teh sum of all the entries so the weights add up to 1
        double radius = Math.ceil(sigma*3);
        double kernelLength =(2*radius)+1;
        double[] kernel = new double[ (int) kernelLength];
        double sum = 0.0;
        for (int pos = 0; pos < kernelLength;pos++){
            double x = pos -radius;
            double kernelValue= Math.exp(-(x*x)/(2*(sigma*sigma)));
            sum = sum+ kernelValue;
            kernel[pos]= kernelValue;
        }
        for (int i = 0; i < kernel.length;i++){
            kernel[i]/= sum;
        }
        return kernel;
    }

    public double[][] makeGaussianKernel2D(double sigma){
        // coverts from 1d to 2d
        double [] kernel1D = makeGaussianKernel(sigma);
        double[][] kernel2D = new double[kernel1D.length][kernel1D.length];
        for(int row =0; row < kernel1D.length; row++){
            for(int column = 0; column < kernel1D.length; column++){
                kernel2D[row][column] = kernel1D[row]*kernel1D[column];
            }
        }
        return kernel2D;
    }
    
    public double[][] gaussianBlur(double[][] src, double sigma){
        //horizontal pass with 1D kernal then vertial pass on result- separable filter
        //2 ID passes give same answer as  full 2dKernel
        //task 1 camp the coordinates at the borders
        Task1 task1 = new Task1();
        double[] kernel = makeGaussianKernel(sigma);
        int radius = kernel.length / 2;
        int height = src.length;
        int width = src[0].length;

        double[][] temp = new double[height][width];
        for(int row = 0; row < height; row++){
            for(int column = 0; column < width; column++){
                double sum = 0.0;
                for(int k = 0; k < kernel.length; k++){
                    int sampleColumn = task1.clamp(column + k - radius, width - 1);
                    sum += src[row][sampleColumn] * kernel[k];
                }
                temp[row][column] = sum;
            }
        }

        double[][] output = new double[height][width];
        for(int row = 0; row < height; row++){
            for(int column = 0; column < width; column++){
                double sum = 0.0;
                for(int k = 0; k < kernel.length; k++){
                    int sampleRow = task1.clamp(row + k - radius, height - 1);
                    sum += temp[sampleRow][column] * kernel[k];
                }
                output[row][column] = sum;
            }
        }
        return output;
    }
    public double[][] differenceOfGaussian(double[][] blurSmall, double[][] blurLarge){
        //returns the per-pixel abs(blurSmall-blurLarge)
        //averages the values at the end
        double [][] output = new double[blurLarge.length][blurLarge[0].length];
        for(int row =0; row < blurLarge.length; row++){
            for(int column = 0; column < blurLarge[0].length; column++){
                output[row][column] = Math.abs(blurSmall[row][column]-blurLarge[row][column]);
            }
        }
        return output;                
    }
    public double[][] averageMaps(double[][][] maps){
        //returns pixel mean of the 4 DoGs so divide by the sum of maps
        double[][] output = new double[maps[0].length][maps[0][0].length];
        for(int row =0; row < maps[0].length; row++){
            for(int column = 0; column < maps[0][0].length; column++){
                double sum = 0;
                for(int m=0; m<maps.length;m++){
                    sum += maps[m][row][column];
                }
            output[row][column] = sum/maps.length;
            }
        }
        return output;
    }

    public double[][] thresholdMap(double[][] map, double threshold){
        //where 00-255 value is above threshold output 255 otherwize output 0
        double[][] output = new double[map.length][map[0].length];
        for(int row =0; row < map.length; row++){
            for(int column = 0; column < map[0].length; column++){
                if(map[row][column] >= threshold){
                    output[row][column] = 255;
                }else{
                    output[row][column]=0;
                }
            }
        }
        return output;
    }

}
