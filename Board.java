import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.PrintWriter;
import java.awt.event.ActionListener;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Queue;

public class Board extends JPanel implements ActionListener {
    private static final int BOARD_WIDTH = 10;
    private static final int BOARD_HEIGHT = 20;
    private static final int TILE_SIZE = 26;
    private static final int PREVIEW_SIZE = 13;
    private static final int START_DELAY = 500;
    private static final int[] HORIZONTAL_KICKS = { 0, -1, 1, -2, 2 };
    private static final Color[] COLORS = { Color.CYAN, Color.BLUE, Color.ORANGE, Color.YELLOW, Color.GREEN,
            Color.MAGENTA, Color.RED };
    private final int[][][] shapes = {
            { { 1, 1, 1, 1 } }, { { 1, 0, 0 }, { 1, 1, 1 } }, { { 0, 0, 1 }, { 1, 1, 1 } },
            { { 1, 1 }, { 1, 1 } }, { { 0, 1, 1 }, { 1, 1, 0 } }, { { 0, 1, 0 }, { 1, 1, 1 } },
            { { 1, 1, 0 }, { 0, 1, 1 } }
    };
    private int[][] board = new int[BOARD_HEIGHT][BOARD_WIDTH];
    private final Queue<Integer> nextPieces = new ArrayDeque<>();
    private final List<Integer> pieceBag = new ArrayList<>();
    private final Timer timer; 
    private final GameCanvas gameCanvas;
    private Tetromino currentPiece;
    private JButton pauseButton;
    private int heldType = -1;
    private int score;
    private int highScore = loadHighScore();
    private int lines;
    private int level = 1;
    private boolean canHold = true;
    private boolean isPaused;
    private boolean isGameOver;


    public Board() {
            setLayout(new BorderLayout());
            setBackground(new Color(16, 19, 27));
            setPreferredSize(new Dimension(400, 690));
            gameCanvas = new GameCanvas();
            add(gameCanvas, BorderLayout.CENTER);
            add(createControls(), BorderLayout.SOUTH);
            timer = new Timer(START_DELAY, this);
            timer.setCoalesce(true);
            fillNextQueue();
            spawnNextPiece();
            installKeyBinding();
            timer.start();

    }

    private JPanel createControls() {
            JPanel controls = new JPanel(new GridLayout(2, 4, 6, 6));
            controls.setBorder(BorderFactory.createEmptyBorder(8, 10, 10, 10));
            controls.setBackground(new Color(16, 19, 27));
            controls.setPreferredSize(new Dimension(400, 112));
            controls.add(createButton("HOLD", this::holdPiece));
            controls.add(createButton("ROTATE", () -> rotateCurrentPiece(true)));
            pauseButton = createButton("PAUSE", this::togglePause);
            controls.add(pauseButton);
            controls.add(createButton("NEW GAME", this::restartGame));
            controls.add(createButton("LEFT", () -> movePiece(-1, 0)));
            controls.add(createButton("SOFT DROP", this::softDrop));
            controls.add(createButton("RIGHT", () -> movePiece(1, 0)));
            controls.add(createButton("HARD DROP", this::hardDrop));
            return controls;

    }

    private JButton createButton(String label, Runnable action) {
        JButton button = new JButton(label);
        button.setForeground(Color.WHITE);
        button.setBackground(new Color(45, 54, 68));
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createLineBorder(new Color(75, 88, 106)));
        button.addActionListener(event -> action.run());
        return button;
    }

    public void installKeyBinding() {
        bindKey("LEFT", "move-left", () -> movePiece(-1, 0));
        bindKey("A", "move-left-a", () -> movePiece(-1, 0));
        bindKey("RIGHT", "move-right", () -> movePiece(1, 0));
        bindKey("D", "move-right-d", () -> movePiece(1, 0));
        bindKey("DOWN", "soft-drop", this::softDrop);
        bindKey("S","soft-drop-s",this::softDrop);
        bindKey("UP", "rotate-clockwise", () -> rotateCurrentPiece(true));
        bindKey("X", "rotate-clockwise", () -> rotateCurrentPiece(true));
        bindKey("Z", "rotate-counterclockwise", () -> rotateCurrentPiece(false));
        bindKey("SPACE", "hard-drop", this::hardDrop);
        bindKey("C", "hold", this::holdPiece);
        bindKey("P", "pause", this::togglePause);
        bindKey("R","restart",this::restartGame);

    }
    private void bindKey(String stroke, String name, Runnable action) {
        KeyStroke keyStroke = KeyStroke.getKeyStroke(stroke);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(keyStroke, name);
        getActionMap().put(name, new AbstractAction() {
        @Override
        public void actionPerformed(ActionEvent event) {
        action.run();
    }
    });
    }
    private void fillNextQueue() {
        while (nextPieces.size() < 5) {
        if (pieceBag.isEmpty()) {
        for (int type = 0; type < shapes.length; type++) {
        pieceBag.add(type);
    }
        Collections.shuffle(pieceBag);
    }
        nextPieces.add(pieceBag.remove(0)); 
    }
    }
    private void spawnNextPiece() {
        fillNextQueue();
        int type = nextPieces.remove();
        fillNextQueue();
        canHold = true;
        setCurrentPiece(type);
    }
    private void setCurrentPiece(int type) {
        int[][] shape = copyShape(shapes[type]);
        currentPiece = new Tetromino((BOARD_WIDTH - shape[0].length) / 2, 0, shape, type + 1);
        if (!checkCollision(currentPiece.getX(), currentPiece.getY(), currentPiece.getShape())) {
        isGameOver = true;
        timer.stop();
    }
        refresh();
    }
    private int[][] copyShape(int[][] shape) {
        int[][] copy = new int[shape.length][];
        for (int row = 0; row < shape.length; row++) {
        copy[row] = shape[row].clone();
    }
        return copy;
    }

    private boolean checkCollision(int newX, int newY, int[][] shape) {
            
        for (int row = 0; row < shape.length; row++) {
                    
        for (int column = 0; column < shape[row].length; column++) {
        if (shape[row][column] == 0) {
        continue;
    }
        int boardX = newX + column;
        int boardY = newY + row;
        if (boardX < 0 || boardX >= BOARD_WIDTH || boardY >= BOARD_HEIGHT) {
        return false;
    }
        if (boardY >= 0 && board[boardY][boardX] != 0) {
        return false;
    }
    }
    }
        return true;
    }

    private void movePiece(int deltaX, int deltaY) {
            if (isPaused || isGameOver || currentPiece == null) {
                    return;
            }
            int newX = currentPiece.getX() + deltaX;
            int newY = currentPiece.getY() + deltaY;
            if (checkCollision(newX, newY, currentPiece.getShape())) {
                    currentPiece.setX(newX);
                    currentPiece.setY(newY);
                    refresh();
            }
    }
      private void softDrop() {
        if (isPaused || isGameOver || currentPiece == null) {
         return;
     }
        int newY = currentPiece.getY() + 1;
        if (checkCollision(currentPiece.getX(), newY, currentPiece.getShape())) {
        currentPiece.setY(newY);
        score++;
        refresh();
        }
    }
    private void hardDrop() {
        if (isPaused || isGameOver || currentPiece == null) {
            return;
     }
        int dropDistance = 0;
        while (checkCollision(currentPiece.getX(), currentPiece.getY() + 1, currentPiece.getShape())) {
        currentPiece.moveDown();
        dropDistance++;
    }
        score += dropDistance * 2;
        lockPiece();
    }
    private void rotateCurrentPiece(boolean clockwise) {
        if (isPaused || isGameOver || currentPiece == null) {
        return;
    }
        int[][] shape = currentPiece.getShape();
        int[][] rotated = new int[shape[0].length][shape.length];
        for (int row = 0; row < shape.length; row++) {
        for (int column = 0; column < shape[row].length; column++) {
        if (clockwise) {
        rotated[column][shape.length - 1 - row] = shape[row][column];
    }  
        else {
        rotated[shape[0].length - 1 - column][row] = shape[row][column];
    }
    }
    }

        int newX = currentPiece.getX() + (shape[0].length - rotated[0].length) / 2;
        int newY = currentPiece.getY() + (shape.length - rotated.length) / 2;
        for (int kick : HORIZONTAL_KICKS) {
        if (checkCollision(newX + kick, newY, rotated)) {
        currentPiece.setX(newX + kick);
        currentPiece.setY(newY);
        currentPiece.setShape(rotated);
        refresh();
        return;
    }
    }
    if (checkCollision(newX, newY - 1, rotated)) {
        currentPiece.setX(newX);
        currentPiece.setY(newY - 1);
        currentPiece.setShape(rotated);
        refresh();
    }
    }

private void holdPiece() {
        if (isPaused || isGameOver || !canHold || currentPiece == null) {
        return;
    }
        int currentType = currentPiece.getColorIndex() - 1;
        if (heldType < 0) {
        heldType = currentType;
        spawnNextPiece();
    }   
        else {
        int swapType = heldType;
        heldType = currentType;
        setCurrentPiece(swapType);
    }
        canHold = false;
        refresh();
    }
    private void lockPiece() {
        int[][] shape = currentPiece.getShape();
        for (int row = 0; row < shape.length; row++) {
        for (int column = 0; column < shape[row].length; column++) {
        if (shape[row][column] == 0) {
        continue;
    }
        int boardY = currentPiece.getY() + row;
        int boardX = currentPiece.getX() + column;
        if (boardY < 0) {
        isGameOver = true;
        timer.stop();
        refresh();
        return;
    }
        board[boardY][boardX] = currentPiece.getColorIndex();
    }
    }
        clearLines();
        if (!isGameOver) {
        spawnNextPiece();
    }
        refresh();
    }
    private void clearLines() {
        int cleared = 0;
        for (int row = BOARD_HEIGHT - 1; row >= 0; row--) {
        boolean fullRow = true;
        for (int column = 0; column < BOARD_WIDTH; column++) {
        if (board[row][column] == 0) {
        fullRow = false;
        break;
    }
    } 
        if (fullRow) {
        cleared++;
        for (int clearRow = 0; clearRow <= row; clearRow++) {
        board[clearRow] = new int[BOARD_WIDTH];
    }
        break;
    }
    }

        if(cleared > 0) {
        int[] lineScores = {0, 100, 300, 500, 800};
        score += lineScores[Math.min(cleared, 4)] * level;
        lines += cleared;
        level = lines / 10 + 1;
        timer.setDelay(Math.max(80, START_DELAY - (level - 1) * 35));
        timer.setInitialDelay(timer.getDelay());
    }
    }

    private void togglePause() {
            if(isGameOver) {
               return;
            }
            isPaused = !isPaused;
            pauseButton.setText(isPaused ? "RESUME" : "PAUSE");
            if(isPaused) {
                    timer.stop();
            } 
            else{
                    timer.start();
            }
            refresh();
    }

    public void restartGame() {
            timer.stop();
            board = new int[BOARD_HEIGHT][BOARD_WIDTH];
            nextPieces.clear();
            pieceBag.clear();
            heldType = -1;
            score = 0;
            lines = 0;
            level = 1;
            canHold = true;
            isPaused = false;
            isGameOver = false;
            pauseButton.setText("PAUSE");
            timer.setDelay(START_DELAY);
            timer.setInitialDelay(START_DELAY);
            fillNextQueue();
            spawnNextPiece();
            if (!isGameOver) {
                    timer.start();
            }
            refresh();
    }

    private int getGhostY() {
            int ghostY = currentPiece.getY();
            while (checkCollision(currentPiece.getX(), ghostY + 1, currentPiece.getShape())) {
                    ghostY++;
            }
            return ghostY;
    }

    private File getHighScoreFile() {
            return new File(System.getProperty("user.home"), ".tetris-high-score");
    }

    private int loadHighScore() {
            try (BufferedReader reader = new BufferedReader(new FileReader(getHighScoreFile()))) {
                    return Integer.parseInt(reader.readLine().trim());
            } catch (Exception ignored) {
                    return 0;
            }
    }

    private void updateHighScore() {
            if (score <= highScore) {
                    return;
            }
            highScore = score;
            try (PrintWriter writer = new PrintWriter(getHighScoreFile())) {
                    writer.println(highScore);
            } catch (Exception ignored) {
            }
    }

    private void refresh() {
            updateHighScore();
            if (gameCanvas != null) {
                    gameCanvas.repaint();
            }
    }
    @Override 
    public void actionPerformed(ActionEvent event) {
            if(isPaused || isGameOver || currentPiece == null) {
                    return;
            }
            int newY = currentPiece.getY() + 1;
            if (checkCollision(currentPiece.getX(), newY, currentPiece.getShape())) {
                currentPiece.setY(newY);
            } 
            else {
                    lockPiece();
            }
            refresh();

    }

    private final class GameCanvas extends JPanel {
        private GameCanvas() {
            setOpaque(true);
            setBackground(new Color(16, 19, 27));
            setPreferredSize(new Dimension(400, 578));
        }

        @Override

        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int boardX = 16;
            int boardY = 48;
            int boardPixelWidth = BOARD_WIDTH * TILE_SIZE;
            int boardPixelHeight = BOARD_HEIGHT * TILE_SIZE;
            int sideX = boardX + boardPixelWidth + 18;
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
            g.drawString("TETRIS", boardX, 26);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
            g.drawString("SCORE " + score, 74, 25);
            g.drawString("LINES " + lines, 155, 25);
            g.drawString("LV " + level, 222, 25);
            g.drawString("BEST " + highScore, 264, 25);
            g.setColor(new Color(7, 9, 14));
            g.fillRect(boardX, boardY, boardPixelWidth, boardPixelHeight);
            for (int row = 0; row < BOARD_HEIGHT; row++) {
                for (int column = 0; column < BOARD_WIDTH; column++) {
                    int x = boardX + column * TILE_SIZE;
                    int y = boardY + row * TILE_SIZE;
                    if (board[row][column] != 0) {
                        drawTile(g, x, y, board[row][column], false);
                    } else {
                        g.setColor(new Color(29, 34, 44));
                        g.drawRect(x, y, TILE_SIZE, TILE_SIZE);
                    }
                }
            }
            if (currentPiece != null && !isGameOver) {
                int ghostY = getGhostY();
                if (ghostY != currentPiece.getY()) {
                    drawPiece(g, currentPiece, boardX, boardY, ghostY, true);
                }
                drawPiece(g, currentPiece, boardX, boardY, currentPiece.getY(), false);
            }
            g.setColor(new Color(85, 98, 118));
            g.drawRect(boardX, boardY, boardPixelWidth, boardPixelHeight);
            drawSidebar(g, sideX, boardY);
            if (isPaused || isGameOver) {
                drawOverlay(g, boardX, boardY, boardPixelWidth, boardPixelHeight);
            }
            g.dispose();
        }
    }

    private void drawPiece(Graphics2D g, Tetromino piece, int boardX, int boardY, int pieceY, boolean ghost) {
            int[][] shape = piece.getShape();
            for (int row = 0; row < shape.length; row++) {
                    for (int column = 0; column < shape[row].length; column++) {
                            if (shape[row][column] != 0) {
                                    drawTile(g, boardX + (piece.getX() + column) * TILE_SIZE,
                                                    boardY + (pieceY + row) * TILE_SIZE, piece.getColorIndex(), ghost);
                            }
                    }
            }
    }

    private void drawTile(Graphics2D g, int x, int y, int colorIndex, boolean ghost) {
            Color color = COLORS[colorIndex - 1];
            if (ghost) {
                    color = new Color(color.getRed(), color.getGreen(), color.getBlue(), 80);
            }
            g.setColor(color);
            g.fillRoundRect(x + 2, y + 2, TILE_SIZE - 4, TILE_SIZE - 4, 5, 5);
            g.setColor(ghost ? color.brighter() : color.darker());
            g.drawRoundRect(x + 2, y + 2, TILE_SIZE - 4, TILE_SIZE - 4, 5, 5);
    }

    private void drawSidebar(Graphics2D g, int sideX, int topY) {
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        g.drawString("HOLD", sideX, topY + 14);
        g.setColor(new Color(30, 36, 47));
        g.fillRoundRect(sideX - 5, topY + 20, 104, 66, 6, 6);
        if (heldType >= 0) {
            drawPreview(g, heldType, sideX - 5, topY + 20, 104, 66);
        } else {
            g.setColor(new Color(153, 163, 178));
            g.drawString("EMPTY", sideX + 27, topY + 57);
        }

        g.setColor(Color.WHITE);
        g.drawString("NEXT", sideX, topY + 108);
        int index = 0;
        for (int type : nextPieces) {
            int previewY = topY + 116 + index * 75;
            g.setColor(new Color(30, 36, 47));
            g.fillRoundRect(sideX - 5, previewY, 104, 66, 6, 6);
            drawPreview(g, type, sideX - 5, previewY, 104, 66);
            index++;
        }
    }

    private void drawPreview(Graphics2D g, int type, int x, int y, int width, int height) {
        int[][] shape = shapes[type];
        int shapeWidth = shape[0].length * PREVIEW_SIZE;
        int shapeHeight = shape.length * PREVIEW_SIZE;
        int startX = x + (width - shapeWidth) / 2;
        int startY = y + (height - shapeHeight) / 2;
        for (int row = 0; row < shape.length; row++) {
            for (int column = 0; column < shape[row].length; column++) {
                if (shape[row][column] != 0) {
                    g.setColor(COLORS[type]);
                    g.fillRoundRect(startX + column * PREVIEW_SIZE + 1,
                            startY + row * PREVIEW_SIZE + 1, PREVIEW_SIZE - 2,
                            PREVIEW_SIZE - 2, 4, 4);
                }
            }
        }
    }
        private void drawOverlay(Graphics2D g, int x, int y, int width, int height) {
            g.setColor(new Color(0, 0, 0, 175));
            g.fillRect(x, y, width, height);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
            String title = isPaused ? "PAUSED" : "GAME OVER";
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(title, x + (width - metrics.stringWidth(title)) / 2, y + height / 2);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            String hint = isPaused ? "Press P or RESUME" : "Press R or NEW GAME";
            g.drawString(hint, x + (width - g.getFontMetrics().stringWidth(hint)) / 2, y + height / 2 + 25);
        }
    
}