package fr.finkit.core;

import ai.djl.Application;
import ai.djl.Model;
import ai.djl.ModelException;
import ai.djl.inference.Predictor;
import ai.djl.ndarray.NDList;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ModelZoo;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.translate.TranslateException;
import fr.finkit.Piece.Piece;
import fr.finkit.Piece.PieceColor;
import fr.finkit.Piece.Position;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class ChessAiService {

    private Model model;

    public ChessAiService() throws ModelException, IOException {
        loadModel();
    }

    private void loadModel() throws ModelException, IOException {
        Criteria<String, String> criteria = Criteria.builder()
                .setTypes(String.class, String.class)
                .optApplication(Application.NLP.TEXT_GENERATION)
                .optModelPath(Paths.get("/home/rmeyer/Downloads/chess-llama.pt"))
                .optEngine("PyTorch")
                .optTranslator(new TextTranslator()) // ton translator existant
                .build();

        this.model = ModelZoo.loadModel(criteria);
    }

    public Position[] suggestMove(Board board) {
        List<Position[]> legalMoves = getAllLegalMoves(board);
        if (legalMoves == null || legalMoves.isEmpty()) {
            return null; // aucun coup possible
        }

        String fen = convertBoardToFEN(board);

        // Encodage: (x1,y1)->(x2,y2)
        StringBuilder movesStr = new StringBuilder();
        for (Position[] move : legalMoves) {
            movesStr.append("(").append(move[0].x()).append(",").append(move[0].y())
                    .append(")->(").append(move[1].x()).append(",").append(move[1].y()).append("), ");
        }
        if (movesStr.length() > 2) {
            movesStr.setLength(movesStr.length() - 2);
        }

        String prompt = "You are a chess assistant. Given the FEN and all legal moves, " +
                "choose the best move and answer ONLY with: x1,y1->x2,y2\n" +
                "FEN: " + fen + "\n" +
                "Legal moves: [" + movesStr + "]\n" +
                "Best move:";

        try (Predictor<String, String> predictor = model.newPredictor(new TextTranslator())) {
            String out = predictor.predict(prompt);
            Position[] parsed = parseMove(out, legalMoves);
            if (parsed != null) {
                return parsed;
            }
            return legalMoves.getFirst(); // fallback
        } catch (TranslateException e) {
            return legalMoves.getFirst();
        }
    }

    // Récupère tous les coups légaux du joueur courant
    private List<Position[]> getAllLegalMoves(Board board) {
        List<Position[]> moves = new ArrayList<>();
        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 8; y++) {
                Position from = new Position(x, y);
                List<Position> legal = board.getLegalMovesForPiece(from);
                if (legal != null) {
                    for (Position to : legal) {
                        moves.add(new Position[]{from, to});
                    }
                }
            }
        }
        return moves;
    }

    // Parsing du coup "x1,y1->x2,y2"
    private Position[] parseMove(String s, List<Position[]> legalMoves) {
        if (s == null) return null;
        String t = s.trim();
        String[] parts = t.replaceAll("[^0-9,->]", "").split("->");
        if (parts.length == 2) {
            try {
                String[] from = parts[0].split(",");
                String[] to = parts[1].split(",");
                if (from.length == 2 && to.length == 2) {
                    int x1 = Integer.parseInt(from[0].trim());
                    int y1 = Integer.parseInt(from[1].trim());
                    int x2 = Integer.parseInt(to[0].trim());
                    int y2 = Integer.parseInt(to[1].trim());
                    Position fromPos = new Position(x1, y1);
                    Position toPos = new Position(x2, y2);

                    for (Position[] m : legalMoves) {
                        if (m[0].equals(fromPos) && m[1].equals(toPos)) {
                            return new Position[]{fromPos, toPos};
                        }
                    }
                }
            } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private String convertBoardToFEN(Board board) {
        StringBuilder fen = new StringBuilder();
        // rang 8 -> 1, fichiers a -> h
        for (int row = 0; row < 8; row++) {
            int emptyCount = 0;
            for (int col = 0; col < 8; col++) {
                Piece piece = board.getTerrain()[row][col];
                if (piece == null) {
                    emptyCount++;
                } else {
                    if (emptyCount > 0) {
                        fen.append(emptyCount);
                        emptyCount = 0;
                    }
                    char symbol = getPieceSymbol(piece);
                    fen.append(symbol);
                }
            }
            if (emptyCount > 0) {
                fen.append(emptyCount);
            }
            if (row < 7) {
                fen.append('/');
            }
        }
        fen.append(' ')
                .append(board.getPlayerTurn() == PieceColor.WHITE ? 'w' : 'b');
        // Castling: mettez "-" si indisponible; sinon KQkq selon l’état exact
        fen.append(" -");
        // En passant: "-" si aucun carré cible
        fen.append(" -");
        // Horloge demi-coups et numéro de coup (à affiner si vous maintenez ces compteurs)
        fen.append(" 0 1");
        return fen.toString();
    }

    private char getPieceSymbol(Piece piece) {
        char c;
        switch (piece.getClass().getSimpleName()) {
            case "Pawn":   c = 'p'; break;
            case "Knight": c = 'n'; break;
            case "Bishop": c = 'b'; break;
            case "Rook":   c = 'r'; break;
            case "Queen":  c = 'q'; break;
            case "King":   c = 'k'; break;
            default:       c = '?'; break;
        }
        return (piece.getColor() == PieceColor.WHITE) ? Character.toUpperCase(c) : c;
    }

    public void close() {
        if (model != null) {
            model.close();
        }
    }

}