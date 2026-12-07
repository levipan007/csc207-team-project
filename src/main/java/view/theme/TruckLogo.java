package view.theme;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import javax.swing.Icon;

/** The truck mark from the Figma "Logo" component, drawn from its exported SVG paths. */
public final class TruckLogo implements Icon {
    private static final float WIDTH = 36f;
    private static final float HEIGHT = 25.54f;
    private static final String[] PATHS = {
        "M15.7009 7.20561C16.8313 7.20561 17.7477 8.12196 17.7477 9.25234V13.0654C17.7477 14.1958 16.8313 "
            + "15.1121 15.7009 15.1121C14.5706 15.1121 13.6542 14.1958 13.6542 13.0654V9.25234C13.6542 8.12196 "
            + "14.5706 7.20561 15.7009 7.20561Z",
        "M24.1682 7.20561C25.2986 7.20561 26.215 8.12196 26.215 9.25234V13.0654C26.215 14.1958 25.2986 "
            + "15.1121 24.1682 15.1121C23.0378 15.1121 22.1215 14.1958 22.1215 13.0654V9.25234C22.1215 8.12196 "
            + "23.0378 7.20561 24.1682 7.20561Z",
        "M31.6542 0C34.0543 0 36 1.94568 36 4.34579V17.972C36 20.3721 34.0543 22.3178 31.6542 22.3178H29.1334"
            + "C28.8264 24.1477 27.2349 25.5421 25.3178 25.5421C23.4006 25.5421 21.8092 24.1477 21.5022 22.3178"
            + "H13.1521C12.845 24.1477 11.2536 25.5421 9.33645 25.5421C7.41929 25.5421 5.82785 24.1477 5.52085 "
            + "22.3178H4.34579C1.94568 22.3178 0 20.3721 0 17.972V13.3178C0 10.9176 1.94568 8.97196 4.34579 "
            + "8.97196H5.52336C6.5918 8.97196 7.45794 8.10582 7.45794 7.03738V4.34579C7.45794 1.94568 9.40362 0 "
            + "11.8037 0H31.6542ZM11.8037 2.41121C10.7353 2.41121 9.86916 3.27736 9.86916 4.34579V7.03738C9.86916 "
            + "9.4375 7.92348 11.3832 5.52336 11.3832H4.34579C3.27736 11.3832 2.41121 12.2493 2.41121 13.3178V17.972"
            + "C2.41121 19.0404 3.27736 19.9065 4.34579 19.9065H5.89316C6.53497 18.6579 7.83594 17.8037 9.33645 "
            + "17.8037C10.837 17.8037 12.1379 18.6579 12.7797 19.9065H21.8745C22.5163 18.6579 23.8172 17.8037 "
            + "25.3178 17.8037C26.8183 17.8037 28.1192 18.6579 28.761 19.9065H31.6542C32.7226 19.9065 33.5888 "
            + "19.0404 33.5888 17.972V4.34579C33.5888 3.27736 32.7226 2.41121 31.6542 2.41121H11.8037Z",
    };
    private static final Path2D SHAPE = parse();

    private final float scale;

    /** @param width drawn width in pixels; the height keeps the logo's proportions */
    public TruckLogo(int width) {
        scale = width / WIDTH;
    }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(x, y);
        g.scale(scale, scale);
        g.setColor(Theme.BG_ACCENT);
        g.fill(SHAPE);
        g.dispose();
    }

    @Override
    public int getIconWidth() {
        return Math.round(WIDTH * scale);
    }

    @Override
    public int getIconHeight() {
        return Math.round(HEIGHT * scale);
    }

    /** Parses the absolute M, C, H, V and Z commands that Figma exported. */
    private static Path2D parse() {
        final Path2D path = new Path2D.Float(Path2D.WIND_EVEN_ODD);
        for (String data : PATHS) {
            final String[] tokens = data.replaceAll("([MCHVZ])", " $1 ").trim().split("\\s+");
            float x = 0;
            float y = 0;
            String command = "M";
            int i = 0;
            while (i < tokens.length) {
                if (Character.isLetter(tokens[i].charAt(0))) {
                    command = tokens[i++];
                    if ("Z".equals(command)) {
                        path.closePath();
                    }
                    continue;
                }
                switch (command) {
                    case "M":
                        x = Float.parseFloat(tokens[i++]);
                        y = Float.parseFloat(tokens[i++]);
                        path.moveTo(x, y);
                        break;
                    case "C":
                        final float x1 = Float.parseFloat(tokens[i++]);
                        final float y1 = Float.parseFloat(tokens[i++]);
                        final float x2 = Float.parseFloat(tokens[i++]);
                        final float y2 = Float.parseFloat(tokens[i++]);
                        x = Float.parseFloat(tokens[i++]);
                        y = Float.parseFloat(tokens[i++]);
                        path.curveTo(x1, y1, x2, y2, x, y);
                        break;
                    case "H":
                        x = Float.parseFloat(tokens[i++]);
                        path.lineTo(x, y);
                        break;
                    case "V":
                        y = Float.parseFloat(tokens[i++]);
                        path.lineTo(x, y);
                        break;
                    default:
                        throw new IllegalStateException("Unsupported path command " + command);
                }
            }
        }
        return path;
    }
}
