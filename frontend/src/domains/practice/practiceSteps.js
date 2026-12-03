/**
 * 단계별 실습의 단계 정의.
 *
 * - line: 사용자가 입력할 줄. 있으면 그 줄이 정상 저장될 때 다음 단계로 넘어간다
 * - completeWhen: 줄 대신 화면 상태로 끝나는 단계(relationalGenerated, sqlGenerated)
 * - 둘 다 없으면 읽기만 하는 단계로, 사용자가 Next를 누른다
 * - target: 안내 팝업이 가리킬 곳(editor, erd, relational, sql, none)
 *
 * 엔티티, 단일·복합·다중값 속성, 이항·N항 관계, 관계 속성을 한 번씩 입력하게 구성한다.
 */
export const PRACTICE_STEPS = Object.freeze([
  {
    id: 'entity-student',
    kind: 'Entity',
    target: 'editor',
    title: 'Create an entity',
    body: 'Every design starts with an entity. It becomes a rectangle in the ER diagram.',
    line: 'Entity Student',
  },
  {
    id: 'attribute-key',
    kind: 'Single attribute',
    target: 'editor',
    title: 'Add a key attribute',
    body: 'An attribute line belongs to the nearest Entity line above it. PK marks the primary key.',
    line: 'id INT PK',
  },
  {
    id: 'attribute-required',
    kind: 'Single attribute',
    target: 'editor',
    title: 'Add a required attribute',
    body: 'Constraints go after the type. NOT NULL means a value is required.',
    line: 'name VARCHAR NOT NULL',
  },
  {
    id: 'composite-start',
    kind: 'Composite attribute',
    target: 'editor',
    title: 'Start a composite attribute',
    body: 'A composite attribute is made of parts, like an address with a city.',
    line: 'COMPOSITE Address',
  },
  {
    id: 'composite-part',
    kind: 'Composite attribute',
    target: 'editor',
    title: 'Add a part',
    body: 'Write each part as Name.part TYPE, below the COMPOSITE line.',
    line: 'Address.city VARCHAR',
  },
  {
    id: 'multivalued',
    kind: 'Multivalued attribute',
    target: 'editor',
    title: 'Add a multivalued attribute',
    body: 'Add [] after the type when one student can have several values, like phone numbers.',
    line: 'phones VARCHAR[]',
  },
  {
    id: 'look-entity',
    kind: 'Look',
    target: 'erd',
    title: 'Read the diagram',
    body: 'Student is a rectangle with its attributes around it. The key is underlined, Address holds its part, and phones is a multivalued attribute.',
  },
  {
    id: 'entity-course',
    kind: 'Entity',
    target: 'editor',
    title: 'Create a second entity',
    body: 'Now add the thing students enroll in.',
    line: 'Entity Course',
  },
  {
    id: 'course-key',
    kind: 'Single attribute',
    target: 'editor',
    title: 'Give it a key',
    body: 'An entity needs a primary key before it can take part in a relationship.',
    line: 'cid INT PK',
  },
  {
    id: 'binary-relationship',
    kind: 'Binary relationship',
    target: 'editor',
    title: 'Connect two entities',
    body: 'A student takes many courses and a course has many students. TOTAL means every student must enroll.',
    line: 'Relation Enroll [Student MANY TOTAL] -- [Course MANY PARTIAL]',
  },
  {
    id: 'relationship-attribute',
    kind: 'Relationship attribute',
    target: 'editor',
    title: 'Describe the relationship',
    body: 'Lines under a Relation line add attributes to the relationship itself, like the grade of an enrollment.',
    line: 'grade VARCHAR',
  },
  {
    id: 'entity-professor',
    kind: 'Entity',
    target: 'editor',
    title: 'Add a third entity',
    body: 'Professors teach courses. Next you will connect three entities at once.',
    line: 'Entity Professor',
  },
  {
    id: 'professor-key',
    kind: 'Single attribute',
    target: 'editor',
    title: 'Give it a key',
    body: 'Same as before: one key attribute.',
    line: 'pid INT PK',
  },
  {
    id: 'nary-relationship',
    kind: 'N-ary relationship',
    target: 'editor',
    title: 'Connect three entities',
    body: 'Keep adding -- [Entity ...] on the same line. ONE on Professor means one professor for each student and course.',
    line: 'Relation Lecture [Student MANY PARTIAL] -- [Course MANY PARTIAL] -- [Professor ONE PARTIAL]',
  },
  {
    id: 'look-relationships',
    kind: 'Look',
    target: 'erd',
    title: 'Two kinds of relationships',
    body: 'Enroll joins two entities and Lecture joins three. Both are diamonds, and the lines show which entities take part.',
  },
  {
    id: 'relational-model',
    kind: 'Relational model',
    target: 'relational',
    title: 'Generate the relational model',
    body: 'Press Generate in the relational model panel. Each entity becomes a table, Address becomes columns, phones gets its own table, and the relationships become tables holding the keys.',
    completeWhen: 'relationalGenerated',
  },
  {
    id: 'sql',
    kind: 'SQL',
    target: 'sql',
    title: 'Generate SQL',
    body: 'Press Generate in the SQL panel. The same lines give PostgreSQL CREATE TABLE statements with keys and foreign keys.',
    completeWhen: 'sqlGenerated',
  },
  {
    id: 'done',
    kind: 'Done',
    target: 'none',
    title: 'You have used the whole syntax',
    body: 'Entities, single, composite and multivalued attributes, binary and n-ary relationships. Keep this workspace or open the docs for the details.',
  },
]);
