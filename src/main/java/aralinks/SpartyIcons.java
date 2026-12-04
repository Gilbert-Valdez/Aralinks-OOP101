package aralinks;

import javafx.scene.shape.FillRule;
import javafx.scene.shape.SVGPath;
import javafx.scene.paint.Color;
import org.w3c.dom.Element;

/** Loads the small, single-path SVG icons used by all dashboard rails. */
final class SpartyIcons {
    private SpartyIcons() {}

    static SVGPath load(String name) {
        String resource = "/icons/sparty/" + name + ".svg";
        try (var stream = SpartyIcons.class.getResourceAsStream(resource)) {
            var document = javax.xml.parsers.DocumentBuilderFactory.newDefaultInstance()
                    .newDocumentBuilder().parse(stream);
            var path = (Element) document.getElementsByTagName("path").item(0);
            SVGPath icon = new SVGPath();
            icon.setContent(path.getAttribute("d"));
            icon.setFill(Color.web(path.getAttribute("fill")));
            icon.setFillRule(FillRule.EVEN_ODD);
            return icon;
        } catch (Exception error) {
            throw new IllegalStateException("Cannot load " + resource, error);
        }
    }

    /** A thin outline icon drawn from raw SVG path data, e.g. the hamburger menu. */
    static SVGPath outline(String pathData) {
        SVGPath icon = new SVGPath();
        icon.setContent(pathData);
        icon.setFill(Color.TRANSPARENT);
        icon.setStroke(Color.web("#A52A3E"));
        icon.setStrokeWidth(1.8);
        return icon;
    }
}
