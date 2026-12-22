# Jumbled design diagrams — report draft

These diagrams keep the broader design from Assignment 3 while distinguishing it from the current working prototype. **Implemented** labels describe current code. **Planned** labels preserve intended requirements that are not currently implemented. Update the planned labels only when the project scope is formally revised.

## 1. UML class diagram

```mermaid
classDiagram
direction LR

class HelloApplication {
  <<boundary>>
  +start(Stage)
}
class HelloController {
  <<boundary/controller>>
  -MovePlanner planner
  -GeminiService geminiService
  -DesktopMoveExecutor executor
  -HistoryStore historyStore
  +onChooseFolderClick()
  +onPreviewClick()
  +onAIPreviewClick()
  +onApplyAIChangesClick()
  +onHistoryClick()
}
class FolderBrowserDialog {
  <<boundary>>
  +show(owner, initialFolder) Optional~Path~
}

class MovePlanner {
  <<control interface / Strategy>>
  +plan(instruction, availableFiles) List~MoveProposal~
}
class LocalMovePlanner {
  <<control / implemented strategy>>
  +plan(instruction, availableFiles) List~MoveProposal~
}
class GeminiService {
  <<control>>
  +planOrganization(instruction, folder, files) CompletableFuture~OrganizationPlan~
  -requestPlan(models, modelIndex, files, content, config, failures)
}
class GeminiConfiguration {
  <<configuration>>
  -apiKey Optional~String~
  -model String
  -fallbackModels List~String~
  +fromEnvironment() GeminiConfiguration
}
class DesktopMoveExecutor {
  <<control>>
  +prepare(root, proposals) List~PlannedMove~
  +execute(move)
}
class HistoryStore {
  <<control/persistence>>
  +begin(root) String
  +record(id, original, current)
  +list() List~Batch~
  +restore(id) RestoreResult
}
class FileClassifier {
  <<control/helper>>
  +categoryFor(fileName) String
}

class MoveProposal {
  <<entity / immutable data>>
  +fileName String
  +destinationFolder String
  +newFileName String
}
class ScannedFileMetadata {
  <<entity / immutable data>>
  +fileName String
  +extension String
  +sizeBytes long
  +relativePath String
  +category String
}
class OrganizationPlan {
  <<entity / nested record>>
  +moves List~MoveProposal~
  +model String
  +fallbackAttempts List~String~
}
class PlannedMove {
  <<entity / nested record>>
  +source Path
  +destination Path
}
class HistoryBatch {
  <<entity / nested record>>
  +id String
  +createdAt Instant
  +root Path
  +items List~HistoryItem~
}
class HistoryItem {
  <<entity / nested record>>
  +original Path
  +current Path
  +restored boolean
}
class RestoreResult {
  <<entity / nested record>>
  +restored int
  +failures List~String~
}

class OrganizationJob {
  <<planned entity from Assignment 3>>
  +root Path
  +instruction String
  +changes List~ProposedChange~
}
class ProposedChange {
  <<planned entity from Assignment 3>>
  +source Path
  +destination Path
  +state ChangeState
}
class FileAsset {
  <<planned entity from Assignment 3>>
  +originalPath Path
  +mediaType String
}
class ImageAsset {
  <<planned specialization>>
  +width int
  +height int
}
class DocumentAsset {
  <<planned specialization>>
  +extractedText String
}
class AnalysisGateway {
  <<planned boundary/interface>>
  +propose(asset, instruction, lookup) ProposedChange
}
class LocalFileGateway {
  <<planned boundary>>
  +scan(root) List~FileAsset~
  +apply(change)
}

HelloApplication --> HelloController : loads FXML controller
HelloController --> FolderBrowserDialog : chooses folder
HelloController --> MovePlanner : requests local plan
LocalMovePlanner ..|> MovePlanner : implements
HelloController --> GeminiService : requests AI plan
GeminiService --> GeminiConfiguration : reads model/key settings
GeminiService --> OrganizationPlan : returns
GeminiService --> ScannedFileMetadata : receives metadata
GeminiService --> MoveProposal : produces proposals
HelloController --> FileClassifier : categorizes scanned files
HelloController --> DesktopMoveExecutor : prepares/applies changes
DesktopMoveExecutor --> PlannedMove : creates/executes
HelloController --> HistoryStore : records/lists/restores batches
HistoryStore --> HistoryBatch : reads/writes
HistoryBatch --> HistoryItem : contains
HistoryStore --> RestoreResult : returns

OrganizationJob ..> ProposedChange : planned batch contains
ProposedChange --> FileAsset : planned source asset
ImageAsset --|> FileAsset : planned subtype
DocumentAsset --|> FileAsset : planned subtype
AnalysisGateway ..> ProposedChange : planned analysis result
LocalFileGateway ..> FileAsset : planned scan result
LocalFileGateway ..> ProposedChange : planned apply
```

**Alignment note.** Current UI markup is `hello-view.fxml`; `HelloController` combines UI event handling and some coordination. Current AI data uses `ScannedFileMetadata`, `MoveProposal`, and `GeminiService.OrganizationPlan`; `DesktopMoveExecutor.PlannedMove` is the validated file-operation pair. Assignment 3's `OrganizationJob`, `ProposedChange`, `FileAsset` subclasses, `AnalysisGateway`, and `LocalFileGateway` remain visible as planned design concepts, not current Java classes. The local scan currently lives in `HelloController` and scans regular files directly inside the selected folder.

## 2. Use-case diagram

```mermaid
flowchart LR
  User([User])
  Gemini([Gemini API])
  Ref([Online reference service\nplanned])
  FS[(Local file system)]

  subgraph Jumbled[ Jumbled file organization and renaming system ]
    UC1([Select a folder])
    UC2([Scan and show top-level files])
    UC3([Describe a move instruction])
    UC4([Preview a local move plan])
    UC5([Describe an AI organization request])
    UC6([Preview AI-proposed moves and names])
    UC7([Review or edit suggested image names])
    UC8([Apply approved changes])
    UC9([View applied-change history])
    UC10([Restore an applied batch])
    UC11([Resolve an ambiguous file\nplanned interaction])
    UC12([Consult online reference\nplanned capability])
    UC13([Analyze document contents\nplanned capability])
  end

  User --- UC1
  User --- UC3
  User --- UC4
  User --- UC5
  User --- UC6
  User --- UC7
  User --- UC8
  User --- UC9
  User --- UC10
  User --- UC11
  User --- UC13
  UC1 -.-> UC2
  UC2 --- FS
  UC4 --- FS
  UC6 --- Gemini
  UC8 --- FS
  UC9 --- FS
  UC10 --- FS
  UC11 -.-> UC6
  UC12 --- Ref
  UC12 -.-> UC6
  UC13 -.-> UC6

  classDef planned stroke-dasharray: 5 5,opacity:0.72;
  class UC11,UC12,UC13,Ref planned;
```

**Alignment note.** The current prototype supports folder selection and top-level scanning, local instruction previews, AI previews, image-name review when the request is about image contents, applying reviewed moves/renames, and history restore. The online-reference actor/use case and the separate ambiguity-resolution interaction are retained from the original design as planned scope. The prototype does not extract document text or consult a reference service.

## 3. System sequence diagram — AI organize a folder

```mermaid
sequenceDiagram
  actor User
  participant J as Jumbled system
  participant FS as Local file system
  participant AI as Gemini API

  User->>J: chooseFolder(path)
  J->>FS: list regular files in selected folder
  FS-->>J: file names
  J-->>User: show selected folder and scanned files
  User->>J: requestPreview(instruction)
  J->>FS: read file metadata
  FS-->>J: metadata for top-level files
  opt Request asks about visible image content
    J->>FS: read supported image bytes
    FS-->>J: image bytes
  end
  J->>AI: generate organization plan(metadata, optional images, instruction)
  alt current model returns a valid plan
    AI-->>J: JSON move and rename proposals
  else retryable model error and another configured model exists
    J->>AI: retry with next configured model
    AI-->>J: JSON move and rename proposals or final error
  else non-retryable or all models fail
    AI-->>J: request error
    J-->>User: show error; no files changed
  end
  J->>J: validate proposal names and destinations
  opt Image names need user review
    J-->>User: show image thumbnails and editable suggestions
    User->>J: confirm edits or keep original names
  end
  J-->>User: show proposed changes for review
  User->>J: approve changes
  J->>FS: validate and move/rename each approved file
  FS-->>J: per-file success or failure
  J->>FS: persist successful operation history
  J-->>User: show applied and failed results
```

**Alignment note.** This is a system sequence diagram: the Jumbled application is one system lifeline. The separate internal class sequence below explains how its current classes collaborate. The online-reference lookup and asynchronous per-file progress updates from the original SSD are not shown as current behavior; the implementation uses JavaFX async completion for the Gemini request, while apply processes its moves on the UI thread.

## 4. Detailed sequence diagram — preview and apply an AI plan

```mermaid
sequenceDiagram
  actor User
  participant UI as HelloController
  participant Config as GeminiConfiguration
  participant Service as GeminiService
  participant Model as Gemini model endpoint
  participant Exec as DesktopMoveExecutor
  participant History as HistoryStore
  participant FS as Local file system

  Note over UI,Config: Configuration is created when the controller is initialized
  User->>UI: choose folder and enter instruction
  UI->>FS: Files.list(folder)
  FS-->>UI: regular top-level file names
  User->>UI: click AI preview
  UI->>FS: build metadata for scanned files
  FS-->>UI: ScannedFileMetadata list
  UI->>Service: planOrganization(instruction, folder, metadata)
  Service->>Service: decide whether image contents are relevant
  opt Image-content request
    Service->>FS: read supported image bytes
    FS-->>Service: image bytes
  end
  Service->>Model: request structured JSON plan
  alt response succeeds
    Model-->>Service: JSON plan
  else retryable error (timeout, 404, 429, 5xx, or I/O)
    Model-->>Service: retryable failure
    loop configured models remain
      Service->>Model: retry with next model
      Model-->>Service: plan or failure
    end
  end
  Service->>Service: parse plan and validate referenced file names
  Service-->>UI: OrganizationPlan (async completion)
  UI->>UI: Platform.runLater(update preview)
  opt image-name review applies
    UI-->>User: show thumbnails and editable names
    User->>UI: confirm edits or keep original names
  end
  UI->>Exec: prepare(folder, proposals)
  Exec->>FS: validate source, safe names, destinations
  FS-->>Exec: validated PlannedMove list or error
  Exec-->>UI: preview moves
  UI-->>User: show reviewable proposal table
  User->>UI: approve apply
  UI->>History: begin(folder)
  History->>FS: write restore batch record
  FS-->>History: history id
  loop each approved PlannedMove
    UI->>Exec: execute(move)
    Exec->>FS: Files.move(source, destination)
    alt move succeeds
      FS-->>Exec: success
      UI->>History: record(historyId, source, destination)
      History->>FS: update batch record
    else move fails
      FS-->>Exec: IOException or SecurityException
      Exec-->>UI: per-file failure
    end
  end
  UI-->>User: show operation results and history entry
```

## 5. Activity diagram — AI organize and restore-safe apply

```mermaid
flowchart TD
  Start((Start)) --> Choose[User chooses a folder]
  Choose --> Scan[Scan regular files in selected folder]
  Scan --> Empty{Any files found?}
  Empty -- No --> EmptyMsg[Show empty-folder message]
  EmptyMsg --> End((End))
  Empty -- Yes --> Prompt[User enters an AI organization instruction]
  Prompt --> Metadata[Build file metadata]
  Metadata --> Images{Prompt asks about image contents?}
  Images -- Yes --> ReadImages[Read supported image bytes within limits]
  Images -- No --> Send
  ReadImages --> Send[Send instruction and inputs to Gemini]
  Send --> Plan{Valid plan returned?}
  Plan -- No --> Retry{Retryable failure and another model configured?}
  Retry -- Yes --> Send
  Retry -- No --> Error[Show failure; leave files unchanged]
  Error --> End
  Plan -- Yes --> Validate[Parse and validate file names and destinations]
  Validate --> Safe{Plan passes local safety checks?}
  Safe -- No --> Error
  Safe -- Yes --> ImageReview{Image-name review needed?}
  ImageReview -- Yes --> ReviewNames[User edits suggested names or keeps originals]
  ImageReview -- No --> Preview
  ReviewNames --> Preview[Show proposed moves and names]
  Preview --> Approve{User approves apply?}
  Approve -- No --> Cancel[Cancel preview; files unchanged]
  Cancel --> End
  Approve -- Yes --> BeginHistory[Create restore batch record]
  BeginHistory --> Apply[Apply each validated move or rename]
  Apply --> Result{Move succeeded?}
  Result -- Yes --> Record[Record original and current paths]
  Result -- No --> Failed[Show per-file failure]
  Record --> More{More proposed files?}
  Failed --> More
  More -- Yes --> Apply
  More -- No --> Summary[Show applied and failed totals]
  Summary --> End
```

**Activity note.** This preserves the original activity diagram’s broader intention while replacing `OrganizationJob` progress, full content reading, ambiguity queueing, and automatic file processing with the prototype’s actual preview-first flow. The original ambiguity-resolution scenario remains represented in the use case diagram as planned scope; it is not claimed as implemented.

## 6. State-transition diagram — proposed change and batch outcomes

```mermaid
stateDiagram-v2
  [*] --> Proposed: planner creates MoveProposal
  Proposed --> Ready: local path and collision validation passes
  Proposed --> Failed: invalid source, unsafe name, or occupied destination
  Proposed --> AwaitingClarification: ambiguity found (planned)
  AwaitingClarification --> Ready: user supplies a valid target (planned)
  AwaitingClarification --> Skipped: user skips this change (planned)
  Ready --> Applied: approved move succeeds
  Ready --> Failed: approved move fails
  Ready --> Cancelled: user cancels preview before apply
  Applied --> Restored: user restores batch and original path is available
  Applied --> PartiallyRestored: batch restore succeeds for some files only
  PartiallyRestored --> Restored: remaining batch files restore successfully
  Skipped --> [*]
  Failed --> [*]
  Cancelled --> [*]
  Restored --> [*]

  note right of Proposed
    The code represents proposals as MoveProposal records,
    then validates them into DesktopMoveExecutor.PlannedMove.
  end note
  note right of Applied
    HistoryStore persists successful source/current paths.
    UI displays Ready, Applied, and Failed outcomes.
  end note
```

**State note.** This keeps the original Proposed/AwaitingClarification/Ready/Applied/Skipped/Failed lifecycle idea and adds restore outcomes. `AwaitingClarification` and `Skipped` are planned states because the prototype has no explicit clarification queue or skip-change action. `PartiallyRestored` is a batch-level outcome. This state diagram describes the workflow; the Java code does not currently implement a `ChangeState` enum or a state-machine class.

## Mapping preserved from the initial design

| Assignment 3 concept | Current representation | Status |
|---|---|---|
| `OrganizerView` | `hello-view.fxml` and `HelloController` | Implemented with different names/combined responsibilities |
| `OrganizationController` | `HelloController` | Implemented equivalent role |
| `OrganizationJob` | Async `CompletableFuture` pipeline; no job entity | Partially represented, no persistent job model |
| `AnalysisGateway` | `GeminiService` | Implemented with different name |
| `LocalFileGateway` | `DesktopMoveExecutor`; folder scanning is in `HelloController` | Split across classes |
| `ProposedChange` | `MoveProposal` + `DesktopMoveExecutor.PlannedMove` | Split into proposal and validated operation data |
| `FileAsset`, `ImageAsset`, `DocumentAsset` | `ScannedFileMetadata` | Current flat metadata record; no inheritance hierarchy |
| Clarification and skip states | No matching UI workflow currently | Retained as intended scope in the report, not claimed as implemented |
| Online reference lookup | No online reference integration currently | Retained as planned scope, not claimed as implemented |

