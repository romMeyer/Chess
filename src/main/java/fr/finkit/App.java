package fr.finkit;

import ai.djl.ModelException;
import fr.finkit.core.Board;
import fr.finkit.gui.BoardView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application {

    @Override
    public void start(Stage stage) throws ModelException, IOException {
        Board board = new Board();
        var view = new BoardView(board, 110, true); // 80px par case (ajuste)

        Scene scene = new Scene(view.getRoot());
        stage.setTitle("Chess");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) { launch(args); }
}
