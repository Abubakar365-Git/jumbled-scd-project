package com.example.jumbleddesktop;

import com.example.jumbled.core.LocalMovePlanner;
import com.example.jumbled.core.MovePlanner;
import com.example.jumbled.core.MoveProposal;
import com.example.jumbled.core.ScannedFileMetadata;
import com.example.jumbleddesktop.DesktopMoveExecutor.PlannedMove;
import javafx.fxml.FXML;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextArea;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

public class HelloController {
    private static final String NAV_ACTIVE_STYLE = "active";
    private static final String EMPTY_FOLDER_MESSAGE = "This folder has no files to organize.";
    private static final String FAILED_STATUS_STYLE = "failed";
    @FXML private Label folderName, statusText, filesCount, typesCount, timeEstimate, previewCaption, proposalCount, scannedFilesCount;
    @FXML private TextField instructionField;
    @FXML private VBox proposalRows;
    @FXML private VBox scannedFileRows;
    @FXML private Button organizeButton;
    @FXML private Button previewButton;
    @FXML private Button overviewNavButton, organizeNavButton, aiPreviewButton, aiApplyButton;
    @FXML private Button historyNavButton;
    @FXML private ScrollPane overviewView, organizeView, historyView;
    @FXML private TextArea organizeInstructionField;
    @FXML private VBox aiProposalRows;
    @FXML private Label organizeFolderName, aiStatusText, aiPreviewCaption, aiProposalCount;
    @FXML private VBox historyRows;
    @FXML private Label historyStatus;

    private final MovePlanner planner = new LocalMovePlanner();
    private final GeminiService geminiService = new GeminiService(GeminiConfiguration.fromEnvironment());
    private long previewRequestId;
    private final DesktopMoveExecutor executor = new DesktopMoveExecutor();
    private final HistoryStore historyStore = new HistoryStore();
    private Path selectedFolder;
    private List<String> files = List.of();
    private List<PlannedMove> preview = List.of();
    private List<PlannedMove> aiPreview = List.of();
    private long aiRequestId;

    @FXML private void initialize() {
        clearRows("Choose a folder to see its proposed file moves.");
        showScannedFiles(List.of());
        clearAiPreview();
        folderName.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
        folderName.setMaxWidth(240);
        organizeInstructionField.textProperty().addListener((obs, oldValue, newValue) -> {
            aiRequestId++;
            if (aiPreviewButton != null) aiPreviewButton.setDisable(false);
            clearAiPreview();
        });
        instructionField.textProperty().addListener((obs, oldValue, newValue) -> {
            if (!preview.isEmpty()) {
                preview = List.of();
                organizeButton.setDisable(true);
                proposalCount.setText("0 moves");
                clearRows("Instruction changed. Preview it again to review the updated plan.");
            }
        });
        refreshHistory();
    }

    @FXML private void onOverviewClick() { showPage("overview"); }

    @FXML private void onOrganizeTabClick() { showPage("organize"); }

    @FXML private void onHistoryClick() { showPage("history"); refreshHistory(); }

    private void showPage(String page) {
        boolean showOverview = page.equals("overview");
        boolean showOrganize = page.equals("organize");
        overviewView.setVisible(showOverview); overviewView.setManaged(showOverview);
        organizeView.setVisible(showOrganize); organizeView.setManaged(showOrganize);
        historyView.setVisible(page.equals("history")); historyView.setManaged(page.equals("history"));
        overviewNavButton.getStyleClass().remove(NAV_ACTIVE_STYLE);
        organizeNavButton.getStyleClass().remove(NAV_ACTIVE_STYLE);
        historyNavButton.getStyleClass().remove(NAV_ACTIVE_STYLE);
        Button selected = showOverview ? overviewNavButton : showOrganize ? organizeNavButton : historyNavButton;
        selected.getStyleClass().add(NAV_ACTIVE_STYLE);
    }

    @FXML private void onAIQuickActionClick(javafx.event.ActionEvent event) {
        String template = (String) ((Button) event.getSource()).getUserData();
        organizeInstructionField.setText(template);
        organizeInstructionField.requestFocus();
        organizeInstructionField.positionCaret(template.length());
    }
    @FXML private void onQuickActionClick(javafx.event.ActionEvent event) {
        String template = (String) ((Button) event.getSource()).getUserData();
        instructionField.setText(template);
        instructionField.requestFocus();
        instructionField.end();
    }

    @FXML private void onChooseFolderClick() {
        final Path folder;
        try {
            folder = FolderBrowserDialog.show(folderName.getScene().getWindow(), selectedFolder).orElse(null);
        } catch (IllegalArgumentException | SecurityException e) {
            statusText.setText("Could not open folder selection: " + readableMessage(e));
            return;
        }
        if (folder == null) return;

        final List<String> scannedFiles;
        try {
            scannedFiles = scanFolder(folder);
        } catch (IOException | java.io.UncheckedIOException | SecurityException e) {
            statusText.setText("Could not read selected folder: " + readableMessage(e));
            return;
        }

        previewRequestId++;
        if (previewButton != null) previewButton.setDisable(false);
        aiRequestId++;
        if (aiPreviewButton != null) aiPreviewButton.setDisable(false);
        clearAiPreview();
        selectedFolder = folder;
        files = scannedFiles;
        clearPreview();
        folderName.setText(folder.toString());
        organizeFolderName.setText(folder.toString());
        folderName.setTooltip(new Tooltip(folder.toString()));
        statusText.setText("Folder selected: " + folder);
        aiStatusText.setText(files.isEmpty() ? EMPTY_FOLDER_MESSAGE : "Folder selected. Add a custom instruction to begin.");
        updateSummary();
        showScannedFiles(files);
        clearRows(files.isEmpty() ? EMPTY_FOLDER_MESSAGE : "Enter an instruction and preview it to see proposed moves.");
    }

    private List<String> availableFiles() throws IOException {
        return scanFolder(selectedFolder);
    }

    private List<String> scanFolder(Path folder) throws IOException {
        try (Stream<Path> entries = Files.list(folder)) {
            return entries.filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
                    .map(path -> path.getFileName().toString()).sorted().toList();
        }
    }

    private static String readableMessage(Exception error) {
        return error.getMessage() == null || error.getMessage().isBlank()
                ? "check folder permissions and try again" : error.getMessage();
    }
    @FXML private void onPreviewClick() {
        clearPreview();
        if (selectedFolder == null) { statusText.setText("Choose a folder first."); return; }
        if (instructionField.getText().isBlank()) { statusText.setText("Enter an instruction before previewing."); return; }
        try {
            showPreview(planner.plan(instructionField.getText(), files), "Local preview ready.");
        } catch (IllegalArgumentException | SecurityException error) {
            String message = error.getMessage() == null ? "Could not prepare this preview." : error.getMessage();
            statusText.setText(message);
            previewCaption.setText("The instruction could not be previewed.");
            clearRows(message);
        }
    }

    @FXML private void onAIPreviewClick() {
        clearAiPreview();
        if (selectedFolder == null) { aiStatusText.setText("Choose a folder first."); return; }
        String instruction = organizeInstructionField.getText().strip();
        if (instruction.isEmpty()) { aiStatusText.setText("Describe how you want the files organized."); return; }
        final List<ScannedFileMetadata> metadata;
        try {
            metadata = buildMetadata(selectedFolder);
        } catch (IOException | SecurityException error) {
            aiStatusText.setText("Could not read file metadata: " + readableMessage(error));
            return;
        }
        if (metadata.isEmpty()) { aiStatusText.setText("The selected folder has no files to organize."); return; }

        aiRequestId++;
        long requestId = aiRequestId;
        Path folder = selectedFolder;
        aiPreviewButton.setDisable(true);
        aiStatusText.setText("Asking Gemini to prepare your plan...");
        aiPreviewCaption.setText("Review the proposed moves and names before applying anything.");
        geminiService.planOrganization(instruction, folder, metadata).whenComplete((proposals, failure) ->
                Platform.runLater(() -> {
                    if (requestId != aiRequestId || selectedFolder == null || !selectedFolder.equals(folder)
                            || !instruction.equals(organizeInstructionField.getText().strip())) return;
                    aiPreviewButton.setDisable(false);
                    if (failure != null) {
                        aiStatusText.setText("Gemini could not prepare a plan: " + failureMessage(failure));
                        aiPreviewCaption.setText("No files have been changed.");
                        return;
                    }
                    List<MoveProposal> reviewedMoves = reviewImageNames(instruction, proposals.moves());
                    if (reviewedMoves == null) {
                        aiStatusText.setText("Image name review canceled. No files have been changed.");
                        aiPreviewCaption.setText("Preview canceled before applying.");
                        return;
                    }
                    showAIPreview(new GeminiService.OrganizationPlan(reviewedMoves, proposals.model(), proposals.fallbackAttempts()));
                }));
    }

    private List<MoveProposal> reviewImageNames(String instruction, List<MoveProposal> moves) {
        if (!GeminiService.shouldAnalyzeImages(instruction)) return moves;
        List<MoveProposal> imageRenames = moves.stream()
                .filter(move -> move.newFileName() != null && !move.newFileName().isBlank())
                .filter(move -> Set.of("jpg", "jpeg", "png", "webp").contains(extension(move.fileName()).toLowerCase(Locale.ROOT)))
                .toList();
        if (imageRenames.isEmpty()) return moves;

        Dialog<List<MoveProposal>> dialog = new Dialog<>();
        dialog.initOwner(organizeView.getScene().getWindow());
        dialog.setTitle("Review image names");
        dialog.setHeaderText("Check each picture beside Gemini’s suggested name. Edit the name or keep the original.");
        ButtonType confirm = new ButtonType("Confirm names", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(confirm, ButtonType.CANCEL);
        VBox rows = new VBox(10);
        List<ImageNameEdit> edits = new java.util.ArrayList<>();
        for (MoveProposal move : imageRenames) {
            Path imagePath = selectedFolder.resolve(move.fileName());
            ImageView imageView = new ImageView(new Image(imagePath.toUri().toString(), 150, 110, true, true, true));
            imageView.setFitWidth(150);
            imageView.setFitHeight(110);
            imageView.setPreserveRatio(true);
            Label current = new Label("Current: " + move.fileName());
            current.getStyleClass().add("row-secondary");
            current.setWrapText(true);
            TextField suggestedName = new TextField(move.newFileName());
            suggestedName.setPromptText("Descriptive file name, including extension");
            CheckBox keepOriginal = new CheckBox("Keep original name");
            keepOriginal.selectedProperty().addListener((obs, wasSelected, isSelected) -> suggestedName.setDisable(isSelected));
            VBox fields = new VBox(7, current, new Label("Suggested name"), suggestedName, keepOriginal);
            HBox row = new HBox(14, imageView, fields);
            row.getStyleClass().add("history-entry");
            rows.getChildren().add(row);
            edits.add(new ImageNameEdit(move, suggestedName, keepOriginal));
        }
        ScrollPane scroll = new ScrollPane(rows);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportWidth(700);
        scroll.setPrefViewportHeight(440);
        scroll.getStyleClass().add("content-scroll");
        dialog.getDialogPane().setContent(scroll);
        dialog.getDialogPane().setPrefWidth(760);
        dialog.setResultConverter(button -> {
            if (!confirm.equals(button)) return null;
            java.util.Map<String, String> replacements = new java.util.HashMap<>();
            for (ImageNameEdit edit : edits) {
                replacements.put(edit.proposal().fileName(), edit.keepOriginal().isSelected()
                        ? "" : edit.suggestedName().getText().strip());
            }
            List<MoveProposal> reviewed = new java.util.ArrayList<>();
            for (MoveProposal move : moves) {
                if (!replacements.containsKey(move.fileName())) reviewed.add(move);
                else reviewed.add(new MoveProposal(move.fileName(), move.destinationFolder(), replacements.get(move.fileName())));
            }
            return List.copyOf(reviewed);
        });
        return dialog.showAndWait().orElse(null);
    }

    private record ImageNameEdit(MoveProposal proposal, TextField suggestedName, CheckBox keepOriginal) {}

    private List<ScannedFileMetadata> buildMetadata(Path folder) throws IOException {
        List<ScannedFileMetadata> metadata = new java.util.ArrayList<>();
        for (String name : scanFolder(folder)) {
            Path file = folder.resolve(name);
            int dot = name.lastIndexOf('.');
            String extension = dot <= 0 || dot == name.length() - 1
                    ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
            metadata.add(new ScannedFileMetadata(name, extension, Files.size(file), name,
                    FileClassifier.categoryFor(name)));
        }
        return List.copyOf(metadata);
    }

    private void showAIPreview(GeminiService.OrganizationPlan plan) {
        List<MoveProposal> proposals = plan.moves();
        if (proposals.isEmpty()) {
            aiStatusText.setText("Gemini found no changes to make.");
            aiPreviewCaption.setText("Try a different instruction.");
            return;
        }
        try {
            aiPreview = executor.prepare(selectedFolder, proposals);
            for (PlannedMove move : aiPreview) aiProposalRows.getChildren().add(createMoveRow(move, "Ready", "ready"));
            aiApplyButton.setDisable(false);
            aiProposalCount.setText(aiPreview.size() + (aiPreview.size() == 1 ? " change" : " changes"));
            aiPreviewCaption.setText("Review every move and new name. Nothing has changed yet.");
            String usedModel = "Gemini plan ready using " + plan.model() + ".";
            if (!plan.fallbackAttempts().isEmpty()) {
                usedModel = "Fallback used: " + String.join(", ", plan.fallbackAttempts())
                        + "; plan ready using " + plan.model() + ".";
            }
            aiStatusText.setText(usedModel + " Review it before applying.");
        } catch (IOException | IllegalArgumentException | SecurityException error) {
            aiStatusText.setText("Gemini suggested an unsafe or conflicting plan: " + readableMessage(error));
            aiPreviewCaption.setText("No files have been changed.");
            clearAiPreview();
        }
    }

    @FXML private void onApplyAIChangesClick() {
        if (aiPreview.isEmpty()) return;
        List<PlannedMove> approved = aiPreview;
        final String historyId;
        try { historyId = historyStore.begin(selectedFolder); }
        catch (IOException | SecurityException error) {
            aiStatusText.setText("Could not start a restore point, so nothing was applied: " + readableMessage(error));
            return;
        }
        aiPreview = List.of();
        aiApplyButton.setDisable(true);
        aiProposalRows.getChildren().clear();
        int moved = 0;
        int historyFailures = 0;
        for (PlannedMove move : approved) {
            try {
                executor.execute(move);
                moved++;
                aiProposalRows.getChildren().add(createMoveRow(move, "Applied", "applied"));
            } catch (IOException | SecurityException error) {
                GridPane row = createMoveRow(move, "Failed", FAILED_STATUS_STYLE);
                Label detail = new Label(error.getMessage() == null ? "The change could not be completed." : error.getMessage());
                detail.getStyleClass().add("error-detail");
                aiProposalRows.getChildren().add(new VBox(3, row, detail));
                continue;
            }
            try {
                historyStore.record(historyId, move.source(), move.destination());
            } catch (IOException | SecurityException error) {
                historyFailures++;
            }
        }
        int failed = approved.size() - moved;
        aiProposalCount.setText(moved + " applied · " + failed + " failed");
        aiPreviewCaption.setText("Operation results");
        aiStatusText.setText("Applied: " + moved + "    Failed: " + failed
                + (historyFailures == 0 ? "" : "    Restore record failed for " + historyFailures + " file(s)"));
        refreshHistory();
        refreshScannedFiles();
    }

    @FXML private void onClearAIInstructionClick() {
        aiRequestId++;
        organizeInstructionField.clear();
        clearAiPreview();
        aiStatusText.setText(selectedFolder == null ? "Choose a folder and describe the task."
                : "Describe what you want Gemini to do.");
    }

    @FXML private void onCancelAIPreviewClick() {
        aiRequestId++;
        if (aiPreviewButton != null) aiPreviewButton.setDisable(false);
        clearAiPreview();
        aiStatusText.setText("Preview canceled. Your files have not been changed.");
    }

    private void clearAiPreview() {
        aiPreview = List.of();
        if (aiProposalRows != null) aiProposalRows.getChildren().clear();
        if (aiApplyButton != null) aiApplyButton.setDisable(true);
        if (aiProposalCount != null) aiProposalCount.setText("0 changes");
        if (aiPreviewCaption != null) aiPreviewCaption.setText("Your files will not change until you approve the preview.");
    }

    private void refreshScannedFiles() {
        if (selectedFolder == null) return;
        try {
            files = availableFiles();
            updateSummary();
            showScannedFiles(files);
            clearPreview();
        } catch (IOException | SecurityException error) {
            aiStatusText.setText("Could not refresh the folder scan: " + readableMessage(error));
        }
    }
    private void showPreview(List<MoveProposal> proposals, String statusPrefix) {
        if (proposals.isEmpty()) {
            statusText.setText(statusPrefix + " No files matched the instruction.");
            previewCaption.setText("No matching files were found.");
            clearRows("No files matched this instruction. Try another instruction or choose a different folder.");
            return;
        }
        try {
            preview = executor.prepare(selectedFolder, proposals);
            for (PlannedMove move : preview) proposalRows.getChildren().add(createMoveRow(move, "Ready", "ready"));
            organizeButton.setDisable(false);
            proposalCount.setText(preview.size() + (preview.size() == 1 ? " move" : " moves"));
            previewCaption.setText("Review the source and destination for each file before applying.");
            statusText.setText(statusPrefix + " No files have been moved.");
        } catch (IOException | IllegalArgumentException | SecurityException error) {
            clearPreview();
            String message = error.getMessage() == null ? "Could not prepare this preview." : error.getMessage();
            statusText.setText(message);
            previewCaption.setText("The instruction could not be previewed.");
            clearRows(message);
        }
    }

    private static String failureMessage(Throwable error) {
        Throwable cause = error;
        while ((cause instanceof java.util.concurrent.CompletionException
                || cause instanceof java.util.concurrent.ExecutionException) && cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null ? "request failed" : cause.getMessage();
    }
    private GridPane createMoveRow(PlannedMove move, String status, String statusClass) {
        GridPane row = new GridPane();
        row.getStyleClass().add("proposal-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setHgap(12);
        ColumnConstraints file = new ColumnConstraints(); file.setMinWidth(190); file.setHgrow(Priority.ALWAYS);
        ColumnConstraints source = new ColumnConstraints(); source.setMinWidth(100); source.setHgrow(Priority.ALWAYS);
        ColumnConstraints destination = new ColumnConstraints(); destination.setMinWidth(140); destination.setHgrow(Priority.ALWAYS);
        ColumnConstraints state = new ColumnConstraints(88); row.getColumnConstraints().addAll(file, source, destination, state);
        String name = move.source().getFileName().toString();
        String ext = extension(name).toLowerCase(Locale.ROOT);
        SvgIcon fileIcon = new SvgIcon(fileIconFor(ext), 27, fileColorFor(ext));
        fileIcon.getStyleClass().add("file-icon");
        Label fileName = new Label(name); fileName.getStyleClass().add("row-primary");
        fileName.setMaxWidth(Double.MAX_VALUE);
        fileName.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
        HBox fileCell = new HBox(10, fileIcon, fileName); fileCell.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(fileName, Priority.ALWAYS);
        Label current = new Label(folderDisplay(move.source().getParent()));
        current.getStyleClass().add("row-secondary");
        current.setTooltip(new Tooltip(move.source().getParent().toString()));
        current.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
        String destinationText = folderDisplay(move.destination().getParent());
        if (!move.source().getFileName().equals(move.destination().getFileName())) {
            destinationText += " / " + move.destination().getFileName();
        }
        Label target = new Label(destinationText);
        target.getStyleClass().add("destination-label");
        target.setTooltip(new Tooltip(move.destination().getParent().toString()));
        target.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
        SvgIcon folderIcon = new SvgIcon("folder", 18, "#efa92e");
        HBox destinationCell = new HBox(8, folderIcon, movementArrow(), target);
        destinationCell.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(target, Priority.ALWAYS);
        Label stateLabel = new Label(status);
        stateLabel.getStyleClass().addAll("state-label", statusClass);
        SvgIcon indicator = new SvgIcon(statusClass.equals(FAILED_STATUS_STYLE) ? "x-circle" : "check-circle", 17,
                statusClass.equals(FAILED_STATUS_STYLE) ? "#cf4c4c" : "#20a568");
        HBox statusCell = new HBox(7, indicator, stateLabel);
        statusCell.setAlignment(Pos.CENTER_LEFT);
        row.add(fileCell, 0, 0);
        row.add(current, 1, 0);
        row.add(destinationCell, 2, 0);
        row.add(statusCell, 3, 0);
        GridPane.setHgrow(fileCell, Priority.ALWAYS);
        GridPane.setHgrow(current, Priority.ALWAYS);
        GridPane.setHgrow(destinationCell, Priority.ALWAYS);
        return row;
    }

    private SvgIcon movementArrow() { return new SvgIcon("arrow-right", 17, "#929bb5"); }

    private static String fileIconFor(String extension) {
        if (extension.equals("pdf")) return "file-pdf";
        if (Set.of("jpg", "jpeg", "png", "gif", "webp", "bmp", "svg").contains(extension)) return "file-image";
        if (Set.of("doc", "docx", "txt", "ppt", "pptx", "xls", "xlsx", "md", "rtf").contains(extension)) return "file-document";
        return "file-generic";
    }

    private static String fileColorFor(String extension) {
        if (extension.equals("pdf")) return "#e55353";
        if (Set.of("jpg", "jpeg", "png", "gif", "webp", "bmp", "svg").contains(extension)) return "#8056d9";
        if (Set.of("doc", "docx", "txt", "ppt", "pptx", "xls", "xlsx", "md", "rtf").contains(extension)) return "#3e79dc";
        return "#657de4";
    }

    @FXML private void onOrganizeClick() {
        if (preview.isEmpty()) return;
        List<PlannedMove> approved = preview;
        final String historyId;
        try { historyId = historyStore.begin(selectedFolder); }
        catch (IOException | SecurityException error) {
            statusText.setText("Could not start a restore point, so nothing was applied: " + readableMessage(error));
            return;
        }
        preview = List.of();
        organizeButton.setDisable(true);
        proposalRows.getChildren().clear();
        int moved = 0;
        int historyFailures = 0;
        for (PlannedMove move : approved) {
            try {
                executor.execute(move); moved++;
                proposalRows.getChildren().add(createMoveRow(move, "Applied", "applied"));
            }
            catch (IOException | SecurityException e) {
                GridPane row = createMoveRow(move, "Failed", FAILED_STATUS_STYLE);
                Label detail = new Label(e.getMessage() == null ? "The move could not be completed." : e.getMessage());
                detail.getStyleClass().add("error-detail");
                VBox result = new VBox(3, row, detail); proposalRows.getChildren().add(result);
                continue;
            }
            try {
                historyStore.record(historyId, move.source(), move.destination());
            } catch (IOException | SecurityException error) {
                historyFailures++;
            }
        }
        int skipped = approved.size() - moved;
        proposalCount.setText(moved + " applied · " + skipped + " failed");
        previewCaption.setText("Operation results");
        statusText.setText("Moved: " + moved + "    Failed: " + skipped
                + (historyFailures == 0 ? "" : "    Restore record failed for " + historyFailures + " file(s)"));
        refreshHistory();
        try {
            files = availableFiles();
            updateSummary();
        } catch (IOException | SecurityException e) {
            statusText.setText("Moved: " + moved + "    Failed: " + skipped
                    + ". Could not refresh the folder scan: " + e.getMessage());
        }
    }

    private void refreshHistory() {
        if (historyRows == null) return;
        historyRows.getChildren().clear();
        try {
            List<HistoryStore.Batch> batches = historyStore.list();
            if (batches.isEmpty()) {
                historyRows.getChildren().add(emptyHistoryMessage("No applied changes yet. Jumbled will save each apply here so you can restore it later."));
                if (historyStatus != null) historyStatus.setText("Applied changes are saved on this computer.");
                return;
            }
            for (HistoryStore.Batch batch : batches) {
                VBox card = new VBox(8);
                card.getStyleClass().add("history-entry");
                HBox line = new HBox(12);
                line.setAlignment(Pos.CENTER_LEFT);
                VBox details = new VBox(4);
                Label heading = new Label(batch.createdAt().toString().replace('T', ' ').replaceAll("\\.\\d+Z$", " UTC"));
                heading.getStyleClass().add("section-title");
                Label description = new Label(batch.items().size() + " changes · " + batch.root());
                description.getStyleClass().add("muted");
                description.setWrapText(true);
                details.getChildren().addAll(heading, description);
                HBox.setHgrow(details, Priority.ALWAYS);
                Button restore = new Button("Restore this apply");
                restore.getStyleClass().add("outline-button");
                restore.setDisable(batch.pendingCount() == 0);
                restore.setUserData(batch.id());
                restore.setOnAction(event -> restoreHistoryBatch((String) restore.getUserData()));
                line.getChildren().addAll(details, restore);
                card.getChildren().add(line);
                long restored = batch.items().size() - batch.pendingCount();
                if (restored > 0) {
                    Label state = new Label(restored + " restored · " + batch.pendingCount() + " remaining");
                    state.getStyleClass().add("muted");
                    card.getChildren().add(state);
                }
                historyRows.getChildren().add(card);
            }
            if (historyStatus != null) historyStatus.setText("Choose an apply to move its files back to their original names and locations.");
        } catch (IOException | SecurityException error) {
            historyRows.getChildren().add(emptyHistoryMessage("Could not read applied changes: " + readableMessage(error)));
        }
    }

    private void restoreHistoryBatch(String id) {
        try {
            HistoryStore.RestoreResult result = historyStore.restore(id);
            refreshHistory();
            if (historyStatus != null) historyStatus.setText(result.failures().isEmpty()
                    ? "Restored " + result.restored() + (result.restored() == 1 ? " file." : " files.")
                    : "Restored " + result.restored() + "; " + result.failures().size()
                            + " could not be restored. " + String.join("; ", result.failures()));
            refreshScannedFiles();
        } catch (IOException | SecurityException error) {
            if (historyStatus != null) historyStatus.setText("Could not restore this apply: " + readableMessage(error));
        }
    }

    private static Label emptyHistoryMessage(String message) {
        Label label = new Label(message);
        label.getStyleClass().add("empty-state");
        label.setWrapText(true);
        return label;
    }

    @FXML private void onResetClick() {
        instructionField.clear();
        clearPreview();
        proposalCount.setText("0 moves");
        previewCaption.setText("Preview the instruction to review planned file moves.");
        if (selectedFolder == null) clearRows("Choose a folder to see its proposed file moves.");
        else clearRows(files.isEmpty() ? EMPTY_FOLDER_MESSAGE : "Enter an instruction and preview it to see proposed moves.");
        statusText.setText(selectedFolder == null ? "Choose a folder to get started." : "Ready to preview an instruction.");
    }

    @FXML private void onCancelClick() {
        clearPreview();
        previewCaption.setText("Preview canceled. Your files have not been changed.");
        clearRows(selectedFolder == null
                ? "Choose a folder to see its proposed file moves."
                : files.isEmpty()
                    ? EMPTY_FOLDER_MESSAGE
                    : "Preview canceled. Your files have not been changed.");
        statusText.setText("Preview canceled.");
    }

    private void updateSummary() {
        filesCount.setText(Integer.toString(files.size()));
        Set<String> types = new TreeSet<>();
        for (String file : files) {
            String suffix = extension(file);
            if (!suffix.equals("FILE")) types.add(suffix.toLowerCase(Locale.ROOT));
        }
        typesCount.setText(types.size() + (types.isEmpty()
                ? ""
                : "  ·  " + String.join(", ", types.stream().limit(4).toList())));
        timeEstimate.setText("Not estimated");
    }

    private void showScannedFiles(List<String> scannedFiles) {
        scannedFilesCount.setText(scannedFiles.size() + (scannedFiles.size() == 1 ? " file" : " files"));
        scannedFileRows.getChildren().clear();
        if (scannedFiles.isEmpty()) {
            Label empty = new Label("Choose a folder to see its files, or select an empty folder.");
            empty.getStyleClass().add("empty-state");
            empty.setWrapText(true);
            scannedFileRows.getChildren().add(empty);
            return;
        }
        for (String name : scannedFiles) {
            String ext = extension(name);
            String normalized = ext.toLowerCase(Locale.ROOT);
            SvgIcon icon = new SvgIcon(fileIconFor(normalized), 23, fileColorFor(normalized));
            icon.getStyleClass().add("file-icon");
            Label filename = new Label(name);
            filename.getStyleClass().add("row-primary");
            filename.setMaxWidth(Double.MAX_VALUE);
            filename.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
            Label type = new Label(ext.equals("FILE") ? "No extension" : "." + normalized);
            type.getStyleClass().add("row-secondary");
            HBox row = new HBox(12, icon, filename, type);
            row.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(filename, Priority.ALWAYS);
            row.getStyleClass().add("scanned-file-row");
            scannedFileRows.getChildren().add(row);
        }
    }

    private void clearPreview() { preview = List.of(); organizeButton.setDisable(true); proposalRows.getChildren().clear(); proposalCount.setText("0 moves"); }
    private void clearRows(String message) {
        proposalRows.getChildren().clear();
        Label empty = new Label(message); empty.getStyleClass().add("empty-state"); empty.setWrapText(true);
        proposalRows.getChildren().add(empty);
    }
    private static String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 || dot == name.length() - 1
                ? "FILE"
                : name.substring(dot + 1).toUpperCase(Locale.ROOT);
    }
    private static String folderDisplay(Path path) {
        Path name = path.getFileName();
        return name == null ? path.toString() : name.toString();
    }
}
