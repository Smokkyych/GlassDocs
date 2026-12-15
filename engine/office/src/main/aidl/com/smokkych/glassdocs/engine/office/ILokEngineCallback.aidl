package com.smokkych.glassdocs.engine.office;

oneway interface ILokEngineCallback {
    void onDocumentReady(int partsCount, long docWidthTwips, long docHeightTwips);
    void onTilesInvalidated(String rectSpec);
    void onStateChanged(String unoCommand, String stateValue);
    void onCursorChanged(String rectSpec);
    void onTextSelectionChanged(String rectsSpec);
    void onTextSelectionStartChanged(String rectSpec);
    void onTextSelectionEndChanged(String rectSpec);
}
