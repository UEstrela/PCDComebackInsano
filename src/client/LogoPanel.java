package client;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

public class LogoPanel extends JPanel {
    private BufferedImage logo;

    public LogoPanel(BufferedImage logo) {
        this.logo = logo;
        setPreferredSize(new Dimension(800, 120));
        setMaximumSize(getPreferredSize());
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (logo != null) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY);
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            double logoAspect = (double) logo.getWidth() / logo.getHeight();
            double panelAspect = (double) width / height;
            int drawWidth, drawHeight;

            if (panelAspect > logoAspect) {
                drawHeight = height;
                drawWidth = (int) (drawHeight * logoAspect);
            } else {
                drawWidth = width;
                drawHeight = (int) (drawWidth / logoAspect);
            }

            int x = (width - drawWidth) / 2;
            int y = (height - drawHeight) / 2;
            g2d.drawImage(logo, x, y, drawWidth, drawHeight, null);
            g2d.dispose();
        }
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(800, 120);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }
}
