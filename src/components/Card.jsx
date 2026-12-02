export default function Card({
  eyebrow,
  title,
  action,
  children,
  className = "",
  id,
}) {
  return (
    <section id={id} className={`card ${className}`.trim()}>
      {(eyebrow || title || action) && (
        <div className="card__header">
          <div>
            {eyebrow && <p className="card__eyebrow">{eyebrow}</p>}
            {title && <h2 className="card__title">{title}</h2>}
          </div>
          {action}
        </div>
      )}
      <div className="card__content">{children}</div>
    </section>
  );
}
