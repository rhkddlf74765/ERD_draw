export function createEmptySqlDocument() {
  return {
    dialect: 'MYSQL',
    statements: [],
    text: '',
  };
}

export function normalizeSqlDocument(document) {
  if (!document || typeof document !== 'object') {
    return createEmptySqlDocument();
  }

  const statements = normalizeStatements(document.statements);
  const dialect = String(document.sqlDialect ?? document.dialect ?? 'MYSQL');

  return {
    dialect,
    statements,
    text: statements.join('\n\n'),
  };
}

function normalizeStatements(statements) {
  if (!Array.isArray(statements)) {
    return [];
  }

  return statements
    .filter((statement) => statement != null)
    .map((statement) => String(statement));
}
