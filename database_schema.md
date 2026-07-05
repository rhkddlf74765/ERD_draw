```mermaid
flowchart TD
      A[Upper Application Service / Facade<br/>ErdDiagramMutationFacade] --> B[ErdDiagramElementPort]
      B --> C[ErdDiagramElementAssembler]

      C --> D[SchemaElementDiagramSourceMapper]
      D --> E[SchemaElementSourceMapper]
      E --> F[SchemaElementSource DTO<br/>EntityTypeSource<br/>RelationshipSource<br/>AttributeSource]

      D --> G[SchemaSourceToDiagramSourceMapper]
      F --> G
      G --> H[DiagramElementSource]

      A --> I[ErdDiagramBuilder]
      H --> I
      I --> J[DiagramElementPatch<br/>DiagramNode + DiagramEdges]

      A --> K{Mutation Type}

      K -->|Create| L[DiagramElementCreator]
      K -->|Update| M[DiagramElementUpdater]
      K -->|Delete| N[DiagramElementDeleter]

      J --> L
      J --> M
      A --> N

      O[Current DiagramData] --> L
      O --> M
      O --> N

      L --> P[Next DiagramData]
      M --> P
      N --> P