public class Tetromino {
    
    private int x;
    private int y;
    private int[][] shape;
    private int colorIndex;

    public Tetromino(int x, int y) {
        this.x = x;
        this.y = y;

    }

    public Tetromino(int x, int y, int[][] shape, int colorIndex) {
        this.x = x;
        this.y = y;
        this.shape = shape;
        this.colorIndex = colorIndex;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public void setX(int x) {
        this.x = x;
    }

    public void setY(int y) {
        this.y = y;
    }

    public int[][] getShape() {
        return shape;
    }

    public void setShape(int[][] shape) {
        this.shape = shape;
    }

    public int getColorIndex() {
        return colorIndex;
    }

    public void moveleft() {
        x--;
    }

    public void moveRight() {
        x++;
    }

    public void moveDown() {
        y++;
    }
}
