import { Link, useLocation } from "react-router-dom";

const links = [
  { href: "/dashboard", label: "Overview", icon: "⌂", route: true },
  { href: "/generate-interview", label: "Generate interview", icon: "✦", route: true },
  { href: "/profile", label: "Profile", icon: "◉", route: true },
  { href: "#sessions", label: "My sessions", icon: "◷" },
  { href: "#analytics", label: "Progress", icon: "↗" },
];

export default function Sidebar() {
  const { pathname } = useLocation();

  return (
    <aside className="sidebar" aria-label="Main navigation">
      <p className="sidebar__label">Workspace</p>
      <nav className="sidebar__nav">
        {links.map(({ href, label, icon, route }) => {
          const active = route && pathname === href;
          const className = `sidebar__link${active ? " sidebar__link--active" : ""}`;
          const to = route || pathname === "/dashboard" ? href : `/dashboard${href}`;
          const content = (
            <>
              <span className="sidebar__icon" aria-hidden="true">
                {icon}
              </span>
              {label}
            </>
          );

          return (
            <Link
              key={href}
              to={to}
              className={className}
              aria-current={active ? "page" : undefined}
            >
              {content}
            </Link>
          );
        })}
      </nav>

      <div className="sidebar__tip">
        <span className="sidebar__tip-icon" aria-hidden="true">
          ✦
        </span>
        <p className="sidebar__tip-title">Your next opportunity starts here</p>
        <p className="sidebar__tip-copy">
          A little practice can make a big difference.
        </p>
      </div>
    </aside>
  );
}
