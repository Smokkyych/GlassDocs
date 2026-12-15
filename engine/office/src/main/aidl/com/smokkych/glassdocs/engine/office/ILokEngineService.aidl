package com.smokkych.glassdocs.engine.office;

import android.os.SharedMemory;
import com.smokkych.glassdocs.engine.office.ILokEngineCallback;

interface ILokEngineService {
    boolean isNativeEngineInstalled();
    void registerCallback(ILokEngineCallback callback);
    void unregisterCallback();

    boolean openDocument(String filePath, String password);
    int getDocumentType();
    int getPartsCount();
    int getCurrentPart();
    void setPart(int partIndex);
    String getPartName(int partIndex);
    long getDocumentWidthTwips();
    long getDocumentHeightTwips();
    String getPartPageRectangles();

    /**
     * Renders an ARGB_8888 tile into SharedMemory (ashmem) to bypass Binder's 1 MB transaction cap.
     */
    boolean renderTile(
        int widthPx,
        int heightPx,
        int tileXTwips,
        int tileYTwips,
        int tileWidthTwips,
        int tileHeightTwips,
        in SharedMemory targetBuffer
    );

    void postUnoCommand(String command, String argsJson);
    void postKeyEvent(int type, int charCode, int keyCode);
    void postPointerEvent(int type, int xTwips, int yTwips, int count);
    void setTextSelection(int type, int xTwips, int yTwips);
    boolean insertText(String text);
    String getSelectedText();
    void resetSelection();

    boolean isActiveDocumentEncrypted();
    boolean saveAs(String outputPath, String format, String filterOptions);
    boolean convertDocument(String inputPath, String outputPath, String targetFormat, String password);
    String getLastError();
    int getLastErrorCode();
    void closeDocument();
}
