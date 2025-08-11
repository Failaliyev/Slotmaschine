package app.fx;

import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;
import java.util.Objects;
import java.util.Random;

public class Slot extends Application {

    // Bildpfade gemäß Projektstruktur: src/assets/*.png
    private static final String[] ICONS = {
            "/assets/cherry.png",
            "/assets/lemon.png",
            "/assets/Download.png",
            "/assets/watermelon.png",
            "/assets/seven.png"
    };

    private static final int ZEILEN = 3, SPALTEN = 3;

    private final Image[] symbole = new Image[ICONS.length];
    private final ImageView[][] felder = new ImageView[ZEILEN][SPALTEN];
    private final Random zufall = new Random();

    private int guthaben = 100;
    private final Spinner<Integer> einsatz = new Spinner<>();
    private final Label guthabenLbl = new Label();
    private final Label meldung = new Label("Viel Erfolg! 🎲");
    private final Button drehenBtn = new Button("DREHEN (Leertaste)");
    private final Button resetBtn  = new Button("Zurücksetzen");

    private boolean dreht = false;

    @Override
    public void start(Stage buehne) {
        // Ressourcen laden (skalierte, weiche Darstellung)
        for (int i = 0; i < ICONS.length; i++) {
            URL u = Objects.requireNonNull(getClass().getResource(ICONS[i]), "Fehlende Ressource: " + ICONS[i]);
            symbole[i] = new Image(u.toExternalForm(), 96, 96, true, true);
        }

        // Kopfzeile
        Label titel = new Label("🎰 Slotmaschine");
        titel.setFont(Font.font(22));
        titel.setStyle("-fx-text-fill:white; -fx-font-weight:900;");

        guthabenLbl.setFont(Font.font(18));
        guthabenLbl.setStyle("-fx-text-fill:white;");
        guthabenAktualisieren();

        einsatz.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 50, 5, 1));
        einsatz.setPrefWidth(80);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox kopf = new HBox(14, titel, spacer, pill("Einsatz:"), einsatz, pill("Guthaben:"), guthabenLbl);
        kopf.setAlignment(Pos.CENTER_LEFT);
        kopf.setPadding(new Insets(12, 16, 8, 16));

        // Raster (3×3)
        GridPane raster = new GridPane();
        raster.setHgap(12); raster.setVgap(12);
        raster.setPadding(new Insets(16));
        raster.setAlignment(Pos.CENTER);

        for (int z = 0; z < ZEILEN; z++) {
            for (int s = 0; s < SPALTEN; s++) {
                ImageView iv = neueZelle(symbole[zufall.nextInt(symbole.length)]);
                felder[z][s] = iv;
                raster.add(iv, s, z);
            }
        }

        // Steuerung
        stylePrimary(drehenBtn);
        styleGhost(resetBtn);
        HBox controls = new HBox(10, drehenBtn, resetBtn);
        controls.setAlignment(Pos.CENTER);

        meldung.setStyle("-fx-text-fill:#cfd3ff; -fx-font-size:14px;");

        VBox mitte = new VBox(12, raster, controls, meldung);
        mitte.setAlignment(Pos.CENTER);
        mitte.setPadding(new Insets(8, 16, 16, 16));

        BorderPane root = new BorderPane(mitte, kopf, null, null, null);
        root.setPrefSize(560, 520);
        root.setStyle(backgroundGradient());

        Scene szene = new Scene(root);
        buehne.setTitle("Slotmaschine");
        buehne.setScene(szene);
        buehne.show();

        // Ereignisse
        drehenBtn.setOnAction(e -> drehen());
        resetBtn.setOnAction(e -> {
            guthaben = 100;
            guthabenAktualisieren();
            setMeldung("Guthaben zurückgesetzt. Möge Fortuna Ihnen gewogen sein.");
        });
        szene.setOnKeyPressed(e -> { if (e.getCode() == KeyCode.SPACE) drehen(); });
    }

    private void drehen() {
        if (dreht) return;

        int eins = einsatz.getValue();
        if (eins > guthaben) { setMeldung("Unzureichendes Guthaben. Bitte reduzieren Sie den Einsatz."); return; }

        dreht = true;
        drehenBtn.setDisable(true);
        setMeldung("Die Walzen laufen …");
        guthaben -= eins; guthabenAktualisieren();

        Timeline[] tl = new Timeline[SPALTEN];
        for (int s = 0; s < SPALTEN; s++) {
            final int sp = s;
            tl[s] = new Timeline(new KeyFrame(Duration.millis(80 + s * 20), ev -> tickSpalte(sp)));
            tl[s].setCycleCount(Timeline.INDEFINITE);
            tl[s].play();
        }

        Image[][] ziel = new Image[ZEILEN][SPALTEN];
        for (int z = 0; z < ZEILEN; z++)
            for (int s = 0; s < SPALTEN; s++)
                ziel[z][s] = symbole[zufall.nextInt(symbole.length)];

        int[] stopp = {900, 1100, 1300};
        for (int s = 0; s < SPALTEN; s++) {
            final int sp = s;
            PauseTransition p = new PauseTransition(Duration.millis(stopp[s]));
            p.setOnFinished(ev -> {
                tl[sp].stop();
                for (int z = 0; z < ZEILEN; z++) felder[z][sp].setImage(ziel[z][sp]);
            });
            p.play();
        }

        PauseTransition abrechnung = new PauseTransition(Duration.millis(stopp[2] + 100));
        abrechnung.setOnFinished(ev -> {
            int gewinn = auszahlung(ziel, eins);
            if (gewinn > 0) {
                guthaben += gewinn; guthabenAktualisieren();
                setMeldung("Gewinn verbucht: +" + gewinn + " – Glückwunsch!");
                glanz(true);
                PauseTransition back = new PauseTransition(Duration.millis(420));
                back.setOnFinished(e -> glanz(false));
                back.play();
            } else {
                setMeldung("Kein Treffer in der Mittellinie. Versuchen Sie Ihr Glück erneut.");
            }
            dreht = false;
            drehenBtn.setDisable(false);
        });
        abrechnung.play();
    }

    private void tickSpalte(int sp) {
        for (int z = 0; z < ZEILEN; z++)
            felder[z][sp].setImage(symbole[zufall.nextInt(symbole.length)]);
    }

    private int auszahlung(Image[][] bild, int einsatz) {
        Image a = bild[1][0], b = bild[1][1], c = bild[1][2];
        if (a == b && b == c) {
            int idx = indexVon(a);
            int faktor = switch (idx) {
                case 0 -> 5;   // Kirsche
                case 1 -> 4;   // Zitrone
                case 2 -> 8;   // Download.png (ersatzweise)
                case 3 -> 12;  // Wassermelone
                case 4 -> 20;  // Sieben
                default -> 0;
            };
            return einsatz * faktor;
        }
        if (a == b || b == c || a == c) return (int)Math.floor(einsatz * 1.5);
        return 0;
    }

    private int indexVon(Image img) {
        for (int i = 0; i < symbole.length; i++) if (symbole[i] == img) return i;
        return -1;
    }

    private ImageView neueZelle(Image img) {
        ImageView iv = new ImageView(img);
        iv.setFitWidth(96); iv.setFitHeight(96);
        iv.setStyle(zellenStil(false));
        return iv;
    }

    private String zellenStil(boolean glow) {
        String basis = "-fx-background-color: linear-gradient(#1a1f33,#0f1426);"
                + "-fx-background-radius:16; -fx-border-radius:16;"
                + "-fx-border-color:#2e3350; -fx-border-width:1;"
                + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.35), 18, 0.2, 0, 6);";
        if (glow) basis += "-fx-effect: dropshadow(gaussian, rgba(56,211,159,0.55), 26, 0.32, 0, 0); -fx-border-color:#38d39f;";
        return basis;
    }

    private void glanz(boolean an) {
        String stil = zellenStil(an);
        for (int z = 0; z < ZEILEN; z++)
            for (int s = 0; s < SPALTEN; s++)
                felder[z][s].setStyle(stil);
    }

    private Label pill(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-text-fill:#dfe4ff; -fx-background-color:#2a2f4a; -fx-background-radius:12; -fx-padding:4 8;");
        return l;
    }

    private void stylePrimary(Button b) {
        b.setStyle("-fx-background-color: linear-gradient(#9b5bf0,#7b54e0); -fx-text-fill:white;"
                + "-fx-background-radius:12; -fx-padding:10 14; -fx-font-weight:700;");
        b.setOnMouseEntered(e -> b.setStyle("-fx-background-color: linear-gradient(#a170ff,#7b54e0); -fx-text-fill:white;"
                + "-fx-background-radius:12; -fx-padding:10 14; -fx-font-weight:700;"));
        b.setOnMouseExited(e -> b.setStyle("-fx-background-color: linear-gradient(#9b5bf0,#7b54e0); -fx-text-fill:white;"
                + "-fx-background-radius:12; -fx-padding:10 14; -fx-font-weight:700;"));
    }

    private void styleGhost(Button b) {
        b.setStyle("-fx-background-color:#20243a; -fx-text-fill:#e9e9ee; -fx-border-color:#303656;"
                + "-fx-border-radius:12; -fx-background-radius:12; -fx-padding:10 14;");
        b.setOnMouseEntered(e -> b.setStyle("-fx-background-color:#262b45; -fx-text-fill:#ffffff; -fx-border-color:#3a426a;"
                + "-fx-border-radius:12; -fx-background-radius:12; -fx-padding:10 14;"));
        b.setOnMouseExited(e -> b.setStyle("-fx-background-color:#20243a; -fx-text-fill:#e9e9ee; -fx-border-color:#303656;"
                + "-fx-border-radius:12; -fx-background-radius:12; -fx-padding:10 14;"));
    }

    private String backgroundGradient() {
        return """
            -fx-background-color:
                radial-gradient(center 10% -20%, radius 120%, rgba(155,91,240,0.22), transparent),
                radial-gradient(center 110% 0%, radius 120%, rgba(111,222,246,0.14), transparent),
                linear-gradient(#141624, #0b0d18);
            """;
    }

    private void guthabenAktualisieren() { guthabenLbl.setText(String.valueOf(guthaben)); }
    private void setMeldung(String s)      { meldung.setText(s); }

    public static void main(String[] args) { launch(args); }
}
