# Shipyard: layers panel (idea, Dec 25)

**What the user asked for (as understood):** in the shipyard's interior editor, each ship layer (deck level) is a *layer in a list/tab strip* like GIMP's Layers dialog, not something set up separately underneath.
* A **layers panel** lists every layer (decks, plus hull/keel where it makes sense), top to bottom. Click one to select/edit it. Eye toggle, rename, reorder (add/remove deck).
* The selected layer is drawn solid; the **neighbouring layer(s) are drawn faint/transparent behind it** (onion skin) so you can line up stairs, hatches, beams and walls between levels. (To confirm: ghost the layer *above*, *below*, or both, with a switch.)
* In the **side view**, the **two ends of the hull** (bow and stern, or the end of the part of the hull that matters at that layer) are drawn on every layer as **vertical guide lines**, labelled with the real length (m / px), so you always see how long the ship, or that layer's hull section, actually is.

**Where it lives:** `src/cp/yard/YardInt.java` (interior editor: `d.decks`, selection `selK`/`selI`, modes build/rooms), drawing in `YardDraw.java`, widgets in `Yui.java` / `YardPanel.java`. A deck is `Design.Deck {x0, x1, y, t, ...}`; its x0/x1 are already its own ends, the hull ends come from the hull outline in `Design`.

**Plan:** 1) layer list model = decks sorted by y (+ hull layer); 2) panel in the side bar with select/eye/add/remove; 3) onion-skin pass in the draw (alpha ~0.25, neighbour of the selected layer, no picking on ghosts); 4) hull-end guide lines + length label, drawn at every layer, no picking; 5) keep the old tools working on the selected layer only. Needs a look at the current yard UI before building; do not start without a screenshot of the interior editor.
