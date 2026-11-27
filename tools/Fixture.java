import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/** Produces a deterministic synthetic equipment label. No photographs or location data. */
class Fixture {
    public static void main(String[] args) throws Exception {
        int w = args.length > 1 ? Integer.parseInt(args[1]) : 3200;
        int h = args.length > 2 ? Integer.parseInt(args[2]) : 2400;
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Random noise = new Random(302);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int v = 198 + noise.nextInt(27);
                image.setRGB(x, y, (v << 16) | (v << 8) | v);
            }
        }
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.scale(w / 3200.0, h / 2400.0);
        for (int i = 0; i < 9; i++) {
            g.setColor(new Color(25, 53, 44));
            g.fillRoundRect(110, 80 + i * 245, 2920, 211, 20, 20);
            g.setColor(new Color[] {Color.ORANGE, Color.CYAN, Color.GREEN}[i % 3]);
            g.fillRect(140, 110 + i * 245, 32, 140);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, 60));
            g.drawString("PZT   /   QF-" + (101 + i), 210, 175 + i * 245);
            g.setFont(new Font("Monospaced", Font.PLAIN, 20));
            g.drawString("24 V DC     0.75 mm²     Klemme X" + i + "   /   0123456789   ÄÖÜ", 210, 237 + i * 245);
        }
        g.dispose();
        ImageIO.write(image, "jpeg", new File(args[0]));
    }
}
