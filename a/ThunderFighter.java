import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;
import javax.swing.*;

public class ThunderFighter extends JPanel implements ActionListener, KeyListener {
    private final int WIDTH = 800;
    private final int HEIGHT = 900;
    private Timer timer;
    private Random random = new Random();

    private double playerX, playerY;
    private final int PLAYER_SIZE = 50;
    private int score;
    private boolean gameOver;
    private boolean left, right, up, down;

    private ArrayList<GameObject> playerBullets;
    private ArrayList<GameObject> enemyBullets; 
    private ArrayList<Enemy> enemies;
    private ArrayList<GameObject> meteors;

    public ThunderFighter() {
        this.setPreferredSize(new Dimension(WIDTH, HEIGHT));
        this.setBackground(Color.BLACK); 
        this.setFocusable(true);
        this.addKeyListener(this);
        resetGame();
        timer = new Timer(16, this);
        timer.start();
    }

    private void resetGame() {
        playerX = WIDTH / 2.0 - (PLAYER_SIZE / 2.0);
        playerY = HEIGHT - 150;
        score = 0;
        gameOver = false;
        playerBullets = new ArrayList<>();
        enemyBullets = new ArrayList<>();
        enemies = new ArrayList<>();
        meteors = new ArrayList<>();
        left = right = up = down = false;
        if (timer != null && !timer.isRunning()) timer.start();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        if (gameOver) {
            drawGameOverScreen(g2d);
            return;
        }

        drawPlayer(g2d);

        // 玩家子彈 (亮藍色雷射)
        g2d.setColor(Color.CYAN);
        for (GameObject b : playerBullets) {
            g2d.fillRect((int)b.x, (int)b.y, 4, 20);
        }

        // 敵方子彈 (電漿感 - 紫色)
        for (GameObject b : enemyBullets) {
            g2d.setColor(new Color(200, 50, 255, 150));
            g2d.fillOval((int)b.x - 2, (int)b.y - 2, b.w + 4, b.h + 4);
            g2d.setColor(Color.WHITE);
            g2d.fillOval((int)b.x + 2, (int)b.y + 2, b.w - 4, b.h - 4);
        }

        for (Enemy e : enemies) drawEnemy(g2d, e);
        for (GameObject m : meteors) drawMeteor(g2d, m);

        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("Segoe UI", Font.BOLD, 24));
        g2d.drawString("SCORE: " + score, 20, 40);
    }

    private void drawPlayer(Graphics2D g2d) {
        int x = (int)playerX; int y = (int)playerY;
        // 推進器火焰
        if (random.nextBoolean()) {
            g2d.setColor(Color.ORANGE);
            g2d.fillOval(x + 15, y + 42, 20, 12);
        }
        // 機翼
        g2d.setColor(new Color(70, 130, 180));
        g2d.fillPolygon(new int[]{x, x+25, x+50}, new int[]{y+40, y+10, y+40}, 3);
        // 機身
        g2d.setPaint(new GradientPaint(x+25, y, Color.WHITE, x+25, y+45, new Color(0, 100, 200)));
        g2d.fillRoundRect(x + 15, y, 20, 45, 10, 10);
    }

    private void drawEnemy(Graphics2D g2d, Enemy e) {
        int x = (int)e.x; int y = (int)e.y;
        g2d.setColor(new Color(100, 20, 20));
        g2d.fillPolygon(new int[]{x, x+40, x+20}, new int[]{y, y, y+45}, 3);
        g2d.setColor(Color.RED);
        g2d.fillOval(x+15, y+8, 10, 10);
    }

    private void drawMeteor(Graphics2D g2d, GameObject m) {
        g2d.setPaint(new RadialGradientPaint(new Point((int)m.x + 25, (int)m.y + 25), m.w, 
                     new float[]{0.0f, 0.8f}, new Color[]{new Color(120, 120, 120), new Color(40, 40, 40)}));
        g2d.fillOval((int)m.x, (int)m.y, m.w, m.h);
        g2d.setColor(new Color(20, 20, 20, 100));
        g2d.drawOval((int)m.x + 10, (int)m.y + 10, 15, 10);
    }

    private void drawGameOverScreen(Graphics2D g2d) {
        g2d.setColor(new Color(0, 0, 0, 200));
        g2d.fillRect(0, 0, WIDTH, HEIGHT);
        g2d.setColor(Color.RED);
        g2d.setFont(new Font("Verdana", Font.BOLD, 60));
        g2d.drawString("MISSION FAILED", WIDTH/2 - 270, HEIGHT/2 - 50);
        g2d.setColor(Color.GREEN);
        g2d.setFont(new Font("Arial", Font.PLAIN, 28));
        g2d.drawString("Press 'R' to Restart", WIDTH/2 - 130, HEIGHT/2 + 80);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (gameOver) return;
        
        double speed = 8.5;
        if (left && playerX > 0) playerX -= speed;
        if (right && playerX < WIDTH - PLAYER_SIZE) playerX += speed;
        if (up && playerY > 0) playerY -= speed;
        if (down && playerY < HEIGHT - PLAYER_SIZE) playerY += speed;

        // --- 調整重點：降低敵人與隕石的生成率 ---
        if (random.nextInt(1000) < 15) enemies.add(new Enemy(random.nextInt(WIDTH - 40), -50));
        if (random.nextInt(1000) < 8) meteors.add(new GameObject(random.nextInt(WIDTH - 60), -80, 60, 60));

        updateLogic();
        checkCollisions();
        repaint();
    }

    private void updateLogic() {
        playerBullets.removeIf(b -> (b.y -= 15) < -30);
        
        Iterator<GameObject> ebIt = enemyBullets.iterator();
        while (ebIt.hasNext()) {
            GameObject b = ebIt.next();
            b.x += b.velX; b.y += b.velY;
            if (b.y > HEIGHT || b.y < -100 || b.x > WIDTH + 100 || b.x < -100) ebIt.remove();
        }

        Iterator<Enemy> eIt = enemies.iterator();
        while (eIt.hasNext()) {
            Enemy en = eIt.next();
            en.y += 4.2;
            if (en.y > HEIGHT) eIt.remove();
            else if (random.nextInt(100) < 2) {
                double dx = (playerX + 25) - (en.x + 20);
                double dy = (playerY + 25) - (en.y + 40);
                double dist = Math.sqrt(dx * dx + dy * dy);
                
                GameObject bullet = new GameObject(en.x + 20, en.y + 40, 12, 12);
                double bSpeed = 3.5; // 慢速子彈
                
                if (dist > 0) {
                    bullet.velX = (dx / dist) * bSpeed;
                    bullet.velY = (dy / dist) * bSpeed;
                }
                enemyBullets.add(bullet);
            }
        }
        meteors.removeIf(m -> (m.y += 3.5) > HEIGHT);
    }

    private void checkCollisions() {
        // 使用稍微縮小的碰撞盒，讓玩家感覺「判斷比較寬鬆」增加成就感
        Rectangle pRect = new Rectangle((int)playerX + 12, (int)playerY + 8, PLAYER_SIZE - 24, PLAYER_SIZE - 16);
        for (GameObject b : enemyBullets) if (pRect.intersects(b.getRect())) gameOver = true;
        for (Enemy en : enemies) if (pRect.intersects(en.getRect())) gameOver = true;
        for (GameObject m : meteors) if (pRect.intersects(m.getRect())) gameOver = true;
        
        if (gameOver) { timer.stop(); return; }
        
        for (int i = 0; i < playerBullets.size(); i++) {
            Rectangle bRect = playerBullets.get(i).getRect();
            for (int j = 0; j < enemies.size(); j++) {
                if (bRect.intersects(enemies.get(j).getRect())) {
                    enemies.remove(j); playerBullets.remove(i--); score += 20; break;
                }
            }
            if (i < 0) continue;
            for (int j = 0; j < meteors.size(); j++) {
                if (bRect.intersects(meteors.get(j).getRect())) {
                    meteors.remove(j); playerBullets.remove(i--); score += 10; break;
                }
            }
        }
    }

    class GameObject {
        double x, y, velX, velY;
        int w, h;
        GameObject(double x, double y, int w, int h) { this.x = x; this.y = y; this.w = w; this.h = h; }
        Rectangle getRect() { return new Rectangle((int)x, (int)y, w, h); }
    }

    class Enemy extends GameObject {
        Enemy(double x, double y) { super(x, y, 40, 45); }
    }

    public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        if (gameOver && k == KeyEvent.VK_R) { resetGame(); repaint(); }
        if (k == KeyEvent.VK_LEFT) left = true;
        if (k == KeyEvent.VK_RIGHT) right = true;
        if (k == KeyEvent.VK_UP) up = true;
        if (k == KeyEvent.VK_DOWN) down = true;
        if (k == KeyEvent.VK_SPACE && !gameOver) playerBullets.add(new GameObject(playerX + 23, playerY, 4, 20));
    }
    public void keyReleased(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.VK_LEFT) left = false; if (k == KeyEvent.VK_RIGHT) right = false;
        if (k == KeyEvent.VK_UP) up = false; if (k == KeyEvent.VK_DOWN) down = false;
    }
    public void keyTyped(KeyEvent e) {}

    public static void main(String[] args) {
        JFrame f = new JFrame("Thunder Fighter - Low Density Mode");
        f.add(new ThunderFighter());
        f.pack();
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.setLocationRelativeTo(null);
        f.setResizable(false);
        f.setVisible(true);
    }
}