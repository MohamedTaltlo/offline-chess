# MT Chess 3.5.3 — Native Android
Completely native Java Android application, no WebView, HTML, JavaScript, or INTERNET permission. Local chess engine, four difficulty levels, fixed board, drag/tap moves, unlimited undo, castling, promotion, en passant, repetition, local save, native Android dialogs, four board styles. The local two-player board stays fixed, with the pieces turning toward the active player between moves. Computer games keep the human side at the bottom. New computer games default to random color, with manual choice available. Active artwork: original 3.1 Staunton silhouettes, recolored porcelain white and charcoal black. Build requires JDK17, Gradle8.9, Android SDK35 and Python CairoSVG to rasterize the bundled SVGs. Run javac -d /tmp/chess app/src/main/java/com/mt/chess/Chess.java tests/NativeChessTest.java && java -cp /tmp/chess com.mt.chess.NativeChessTest, python scripts/render_pieces.py, gradle assembleDebug. APKs are signed with the CI debug key; a previous installation signed by another key must be uninstalled before installing.

Version 3 uses original generated emerald-and-gold artwork for the launcher and ten UI icons. Bundled WebP atlases are raster source assets; scripts/render_brand.py crops them and generates Android PNG resources. Run this script alongside render_pieces.py before Gradle.

Version 3.1 uses original shaded Staunton artwork generated from the vector source in scripts/render_pieces.py. The move history is stored internally but hidden from the playing screen.

Version 3.2 uses the Trimmed 3D renders from Staunton-Pieces. Only this piece set is active. The board is natively drawn with a gold-trimmed frame, contrasting tile gradients, and outside coordinates.

Version 3.3 restores the 3.1 board layout and silhouettes, renders pieces at 512px with neutral white and charcoal palettes, and improves board and coordinate contrast. The 3.2 art remains in source history but is not packaged.

Version 3.5 was rebuilt from 3.3.0 rather than 3.4.0. The original positional evaluation and separated search depths (1, 2, 3 and up to 5 plies) are preserved. A small repertoire of sound first moves ensures variation for stronger levels; afterwards opening and subsequent moves are sampled only from equal or near-best candidates; the search checks legal moves, terminal results and repetition, and returns the last fully completed depth if interrupted. Movement, turn rotation, and the result reveal are sequenced; captures, en passant, castling, promotion, draws and undo are covered by regression tests.

Version 3.5.1 enhances the native result scene only: 6.5-second presentation with independent victory, computer-defeat and draw visuals, playful rotating defeat lines for computer games and an opposite-facing loser ribbon for local matches, a dismiss-on-tap interaction, and replay from the result status. The chess engine and move animation are unchanged.

Version 3.5.2 fixes overlapping Arabic result text by shaping it with native Android StaticLayout in real device pixels, preserving bidirectional text and the local-player rotation. Result typography is larger and the cards have more vertical space. Engine, gameplay and celebration timing are unchanged.

Version 3.5.3 simplifies result cards by removing the redundant result detail and dismiss hint, reducing card height and keeping the reason in the game status. Native Arabic text handling, celebration duration and tap-to-dismiss remain unchanged.
