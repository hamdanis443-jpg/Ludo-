package com.example.chess.data

import com.example.chess.model.ChessLesson
import com.example.chess.model.LessonStep

/**
 * Curated offline interactive Chess lessons and mini puzzles written in simple English.
 * Every position is verified legal against ChessEngine.
 */
object ChessLessons {

    val all: List<ChessLesson> = listOf(
        // --- BASICS: PIECE MOVEMENT ---
        ChessLesson(
            id = "pawn",
            category = "Pieces",
            title = "How the Pawn Moves",
            summary = "Steps forward and captures diagonally.",
            steps = listOf(
                LessonStep(
                    title = "First Pawn Push",
                    instruction = "From its starting row, a pawn can jump 2 squares forward. Push the e2 pawn to e4!",
                    fen = "4k3/8/8/8/8/8/4P3/4K3 w - - 0 1",
                    expectedMovesUci = listOf("e2e4"),
                    hintMoveUci = "e2e4",
                    hintText = "Tap the pawn on e2, then tap e4.",
                    successText = "Great! Moving forward controls the center of the board.",
                    highlightSquares = listOf("e2", "e4")
                ),
                LessonStep(
                    title = "Diagonal Capture",
                    instruction = "Pawns capture one square diagonally forward. Capture the black pawn on d5!",
                    fen = "4k3/8/8/3p4/4P3/8/8/4K3 w - - 0 1",
                    expectedMovesUci = listOf("e4d5"),
                    hintMoveUci = "e4d5",
                    hintText = "Tap your pawn on e4 and take the black pawn on d5.",
                    successText = "Nice capture! Pawns attack diagonally, never straight ahead.",
                    highlightSquares = listOf("e4", "d5")
                )
            )
        ),
        ChessLesson(
            id = "rook",
            category = "Pieces",
            title = "How the Rook Moves",
            summary = "Slides in straight lines across ranks and files.",
            steps = listOf(
                LessonStep(
                    title = "Slide Straight",
                    instruction = "Rooks move up, down, left, or right as far as the path is open. Capture the pawn on a7!",
                    fen = "4k3/p7/8/8/8/8/8/R3K3 w - - 0 1",
                    expectedMovesUci = listOf("a1a7"),
                    hintMoveUci = "a1a7",
                    hintText = "Move your rook straight up the a-file to a7.",
                    successText = "Awesome! Open files make rooks super powerful.",
                    highlightSquares = listOf("a1", "a7")
                ),
                LessonStep(
                    title = "Sideways Attack",
                    instruction = "Now slide your rook across the rank to capture the black knight on g7!",
                    fen = "4k3/R5n1/8/8/8/8/8/4K3 w - - 0 1",
                    expectedMovesUci = listOf("a7g7"),
                    hintMoveUci = "a7g7",
                    hintText = "Move the rook straight right from a7 to g7.",
                    successText = "Well done! Rooks dominate long straight lines.",
                    highlightSquares = listOf("a7", "g7")
                )
            )
        ),
        ChessLesson(
            id = "bishop",
            category = "Pieces",
            title = "How the Bishop Moves",
            summary = "Slides diagonally and stays on one color.",
            steps = listOf(
                LessonStep(
                    title = "Diagonal Slide",
                    instruction = "A bishop always stays on the same color squares. Capture the pawn on g5!",
                    fen = "4k3/8/8/6p1/8/8/8/2B1K3 w - - 0 1",
                    expectedMovesUci = listOf("c1g5"),
                    hintMoveUci = "c1g5",
                    hintText = "Slide the bishop diagonally up-right from c1 to g5.",
                    successText = "Perfect! Two bishops together cover every square color.",
                    highlightSquares = listOf("c1", "g5")
                )
            )
        ),
        ChessLesson(
            id = "knight",
            category = "Pieces",
            title = "How the Knight Moves",
            summary = "Jumps in an L-shape over other pieces.",
            steps = listOf(
                LessonStep(
                    title = "Jump Over Pieces",
                    instruction = "Knights are the only piece that can jump! Jump over your pawns to c3 or a3.",
                    fen = "4k3/8/8/8/8/8/PPPPPPPP/RN2K2R w - - 0 1",
                    expectedMovesUci = listOf("b1c3", "b1a3"),
                    hintMoveUci = "b1c3",
                    hintText = "Move the knight from b1 in an L-shape to c3.",
                    successText = "Great jump! Knights love the center of the board.",
                    highlightSquares = listOf("b1", "c3")
                ),
                LessonStep(
                    title = "Win a Free Piece",
                    instruction = "Jump your knight in an L-shape to capture the black rook on e5!",
                    fen = "4k3/8/8/4r3/8/3N4/8/4K3 w - - 0 1",
                    expectedMovesUci = listOf("d3e5"),
                    hintMoveUci = "d3e5",
                    hintText = "Two up, one right: jump from d3 to e5.",
                    successText = "Boom! You just won a rook with a knight jump.",
                    highlightSquares = listOf("d3", "e5")
                )
            )
        ),
        ChessLesson(
            id = "queen",
            category = "Pieces",
            title = "How the Queen Moves",
            summary = "Combines the rook and bishop.",
            steps = listOf(
                LessonStep(
                    title = "Most Powerful Piece",
                    instruction = "The queen moves straight AND diagonally. Capture the pawn on h5!",
                    fen = "4k3/8/8/7p/8/8/8/3QK3 w - - 0 1",
                    expectedMovesUci = listOf("d1h5"),
                    hintMoveUci = "d1h5",
                    hintText = "Slide the queen diagonally from d1 all the way to h5.",
                    successText = "Nice! Protect your queen early while she stays active.",
                    highlightSquares = listOf("d1", "h5")
                )
            )
        ),
        ChessLesson(
            id = "king",
            category = "Pieces",
            title = "How the King Moves",
            summary = "Moves one step in any direction, never into danger.",
            steps = listOf(
                LessonStep(
                    title = "One Safe Step",
                    instruction = "The king moves one square at a time. Capture the unprotected pawn on e5!",
                    fen = "7k/8/8/4p3/4K3/8/8/8 w - - 0 1",
                    expectedMovesUci = listOf("e4e5"),
                    hintMoveUci = "e4e5",
                    hintText = "Step your king one square up to e5.",
                    successText = "Good! Remember, your king can never move onto an attacked square.",
                    highlightSquares = listOf("e4", "e5")
                )
            )
        ),

        // --- SPECIAL RULES ---
        ChessLesson(
            id = "checkmate",
            category = "Rules",
            title = "Check & Checkmate",
            summary = "Trap the enemy king so it cannot escape.",
            steps = listOf(
                LessonStep(
                    title = "Deliver Check",
                    instruction = "Attack the black king! Move your rook to put the king in check.",
                    fen = "4k3/8/8/8/8/8/8/R3K3 w - - 0 1",
                    expectedMovesUci = listOf("a1a8"),
                    hintMoveUci = "a1a8",
                    hintText = "Slide the rook to a8 to attack the black king across the top rank.",
                    successText = "Check! The enemy king must escape, block, or capture.",
                    highlightSquares = listOf("a1", "a8")
                ),
                LessonStep(
                    title = "Deliver Checkmate!",
                    instruction = "When the king is in check with no escape, it is checkmate! Move the queen to f7.",
                    fen = "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4",
                    expectedMovesUci = listOf("h5f7"),
                    hintMoveUci = "h5f7",
                    hintText = "Take f7 with your queen. Your bishop protects her!",
                    successText = "Checkmate! The black king has nowhere to go.",
                    highlightSquares = listOf("h5", "f7")
                )
            )
        ),
        ChessLesson(
            id = "castling",
            category = "Rules",
            title = "Castling",
            summary = "Tuck your king to safety and activate your rook.",
            steps = listOf(
                LessonStep(
                    title = "Kingside Castle",
                    instruction = "Move your king 2 squares toward the rook to castle! Tap e1, then g1.",
                    fen = "4k3/8/8/8/8/8/5PPP/4K2R w K - 0 1",
                    expectedMovesUci = listOf("e1g1"),
                    hintMoveUci = "e1g1",
                    hintText = "Slide your king from e1 to g1. The rook jumps over to f1!",
                    successText = "Well done! Castle early in real games to keep your king safe.",
                    highlightSquares = listOf("e1", "g1", "h1")
                )
            )
        ),
        ChessLesson(
            id = "en_passant",
            category = "Rules",
            title = "En Passant",
            summary = "Special pawn capture when an enemy pawn jumps two squares.",
            steps = listOf(
                LessonStep(
                    title = "Capture In Passing",
                    instruction = "Black just jumped d7 to d5 past your pawn. Capture it en passant on d6!",
                    fen = "4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1",
                    expectedMovesUci = listOf("e5d6"),
                    hintMoveUci = "e5d6",
                    hintText = "Move your pawn from e5 diagonally to the empty square d6.",
                    successText = "Awesome! En passant must be played right away on the very next move.",
                    highlightSquares = listOf("e5", "d6", "d5")
                )
            )
        ),
        ChessLesson(
            id = "promotion",
            category = "Rules",
            title = "Pawn Promotion",
            summary = "Turn a pawn into a Queen on the last row.",
            steps = listOf(
                LessonStep(
                    title = "Promote to Queen",
                    instruction = "Push your pawn to the last row (e8) and choose a Queen!",
                    fen = "7k/4P3/8/8/8/8/8/4K3 w - - 0 1",
                    expectedMovesUci = listOf("e7e8q", "e7e8r", "e7e8b", "e7e8n"),
                    hintMoveUci = "e7e8q",
                    hintText = "Move your pawn from e7 to e8, then pick the Queen.",
                    successText = "Promoted! You now have a brand-new Queen on the board.",
                    highlightSquares = listOf("e7", "e8")
                )
            )
        ),

        // --- OPENING TIPS ---
        ChessLesson(
            id = "opening_tips",
            category = "Openings",
            title = "3 Golden Opening Tips",
            summary = "Control the center, develop pieces, and castle early.",
            steps = listOf(
                LessonStep(
                    title = "1. Control the Center",
                    instruction = "Start by placing a pawn in the center on e4 or d4.",
                    fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
                    expectedMovesUci = listOf("e2e4", "d2d4"),
                    hintMoveUci = "e2e4",
                    hintText = "Push your king's pawn from e2 to e4.",
                    successText = "Great start! Center pawns give your pieces room to move.",
                    highlightSquares = listOf("e2", "e4", "d4", "d5", "e5")
                ),
                LessonStep(
                    title = "2. Develop Your Knight",
                    instruction = "Bring knights and bishops out early. Develop your knight to f3 attacking e5!",
                    fen = "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2",
                    expectedMovesUci = listOf("g1f3", "b1c3", "f1c4"),
                    hintMoveUci = "g1f3",
                    hintText = "Move your knight from g1 to f3 to attack the e5 pawn.",
                    successText = "Nice development! Every piece wants to join the game.",
                    highlightSquares = listOf("g1", "f3")
                ),
                LessonStep(
                    title = "3. Castle Early",
                    instruction = "Your king and rook are ready. Castle kingside to protect your king!",
                    fen = "r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4",
                    expectedMovesUci = listOf("e1g1"),
                    hintMoveUci = "e1g1",
                    hintText = "Tap e1 then g1 to tuck your king safely away.",
                    successText = "Text-book opening! Safe king, active rook, strong center.",
                    highlightSquares = listOf("e1", "g1")
                )
            )
        ),

        // --- MINI PUZZLES ---
        ChessLesson(
            id = "puzzle_backrank",
            category = "Puzzles",
            title = "Puzzle: Back-Rank Mate",
            summary = "Use the opponent's pawns as a trap.",
            steps = listOf(
                LessonStep(
                    title = "Mate in 1",
                    instruction = "The black king is trapped behind its pawns. Find checkmate in 1 move!",
                    fen = "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
                    expectedMovesUci = listOf("d1d8"),
                    hintMoveUci = "d1d8",
                    hintText = "Slide your rook straight up to d8!",
                    successText = "Checkmate! Always give your king a breathing square later.",
                    highlightSquares = listOf("d1", "d8")
                )
            )
        ),
        ChessLesson(
            id = "puzzle_fork",
            category = "Puzzles",
            title = "Puzzle: Royal Knight Fork",
            summary = "Attack the king and queen at the exact same time.",
            steps = listOf(
                LessonStep(
                    title = "King & Queen Fork",
                    instruction = "Jump your knight to check the black king AND attack the queen at the same time!",
                    fen = "4k3/8/8/1N1q4/8/8/8/4K3 w - - 0 1",
                    expectedMovesUci = listOf("b5c7"),
                    hintMoveUci = "b5c7",
                    hintText = "Jump from b5 to c7 — you check the king on e8 and fork the queen on d5!",
                    successText = "Boom! The king must move, so you win the queen for free.",
                    highlightSquares = listOf("b5", "c7", "e8", "d5")
                ),
                LessonStep(
                    title = "Classic Royal Fork",
                    instruction = "Move your knight to c7 to attack BOTH the black king on e8 and the rook on a8!",
                    fen = "r3k3/8/8/1N6/8/8/8/4K3 w - - 0 1",
                    expectedMovesUci = listOf("b5c7"),
                    hintMoveUci = "b5c7",
                    hintText = "Jump from b5 to c7 — both king and rook are trapped!",
                    successText = "Royal fork! The king must move, leaving the rook for free.",
                    highlightSquares = listOf("b5", "c7")
                )
            )
        ),
        ChessLesson(
            id = "puzzle_queen_mate",
            category = "Puzzles",
            title = "Puzzle: Queen Support Mate",
            summary = "Team up your king and queen to mate.",
            steps = listOf(
                LessonStep(
                    title = "Mate in 1",
                    instruction = "Your king supports the queen up close. Deliver checkmate in 1 move!",
                    fen = "6k1/1Q6/6K1/8/8/8/8/8 w - - 0 1",
                    expectedMovesUci = listOf("b7g7", "b7b8", "b7a8", "b7c8"),
                    hintMoveUci = "b7g7",
                    hintText = "Bring your queen to g7 right in front of the king.",
                    successText = "Checkmate! Remember your king protects the queen on g7.",
                    highlightSquares = listOf("b7", "g7")
                )
            )
        ),
        ChessLesson(
            id = "puzzle_free_piece",
            category = "Puzzles",
            title = "Puzzle: Spot the Free Bishop",
            summary = "Always check if an enemy piece is unprotected.",
            steps = listOf(
                LessonStep(
                    title = "Win Free Material",
                    instruction = "Black forgot to guard the bishop on c5. Capture it safely with your knight!",
                    fen = "4k3/8/8/2b5/4N3/8/8/4K3 w - - 0 1",
                    expectedMovesUci = listOf("e4c5"),
                    hintMoveUci = "e4c5",
                    hintText = "Jump your knight from e4 to c5 to win the free bishop.",
                    successText = "Well spotted! Always scan for unguarded enemy pieces.",
                    highlightSquares = listOf("e4", "c5")
                )
            )
        ),
        ChessLesson(
            id = "puzzle_pin",
            category = "Puzzles",
            title = "Puzzle: Pin to the King",
            summary = "Freeze an enemy piece in front of its king.",
            steps = listOf(
                LessonStep(
                    title = "Win With a Pin",
                    instruction = "Black's knight sits right in front of the king. Slide your rook to e1 to pin it!",
                    fen = "4k3/4n3/8/8/8/8/8/R5K1 w - - 0 1",
                    expectedMovesUci = listOf("a1e1"),
                    hintMoveUci = "a1e1",
                    hintText = "Move your rook to e1 so the knight cannot move off the e-file.",
                    successText = "Pinned! The knight cannot move because it would expose the king.",
                    highlightSquares = listOf("a1", "e1", "e7", "e8")
                )
            )
        )
    )
}
