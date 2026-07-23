import styles from './DslEditor.module.css';

export function DslEditor({ title = 'DSL Editor', children }) {
  return (
    <section className={styles.container}>
      <h2 className={styles.title}>{title}</h2>
      {children}
    </section>
  );
}
