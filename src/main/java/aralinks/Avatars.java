package aralinks;

import aralinks.users.User;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/** Round profile pictures: the user's uploaded photo, or their initials when there is none. */
final class Avatars {
    private static final Map<String, Image> cache = new HashMap<>();
    private Avatars() {}

    /** e.g. "Ben Reyes" → "BR", "Ben" → "BE". */
    static String initials(String name) {
        String[] parts = name.trim().split("\\s+");
        return parts.length > 1
                ? ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase()
                : parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
    }

    /**
     * A circle of the given size. The initials label carries the page's own avatar style class,
     * so it keeps the existing colours; the photo, if any, is laid over it and cropped to a circle.
     */
    static StackPane circle(User user, double size, String styleClass) {
        Label initials = new Label(initials(user.getName()));
        initials.getStyleClass().add(styleClass);
        initials.setAlignment(Pos.CENTER);
        initials.setMinSize(size, size);
        initials.setPrefSize(size, size);
        initials.setMaxSize(size, size);
        StackPane frame = new StackPane(initials);
        frame.setMinSize(size, size);
        frame.setMaxSize(size, size);
        Image photo = photo(user);
        if (photo != null) {
            double side = Math.min(photo.getWidth(), photo.getHeight());
            ImageView view = new ImageView(photo);
            view.setViewport(new Rectangle2D((photo.getWidth() - side) / 2, (photo.getHeight() - side) / 2, side, side));
            view.setFitWidth(size);
            view.setFitHeight(size);
            view.setSmooth(true);
            view.setClip(new Circle(size / 2, size / 2, size / 2));
            frame.getChildren().add(view);
        }
        return frame;
    }

    /** Opens a file picker and saves the chosen picture on the account. Returns true if it changed. */
    static boolean choosePhoto(Window owner, User user) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose a profile picture");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        File file = chooser.showOpenDialog(owner);
        if (file == null) return false;
        String uri = file.toURI().toString();
        Image image = new Image(uri);
        if (image.isError() || image.getWidth() <= 0)
            throw new IllegalArgumentException("That file couldn't be opened as a picture. Try a PNG or JPG.");
        cache.put(uri, image);
        user.setPhotoUri(uri);
        return true;
    }

    private static Image photo(User user) {
        String uri = user.getPhotoUri();
        if (uri.isEmpty()) return null;
        Image image = cache.computeIfAbsent(uri, Image::new);
        return image.isError() ? null : image;
    }
}
