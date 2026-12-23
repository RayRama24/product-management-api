import { useAuth } from '../context/AuthContext';

export default function Navbar() {
  const { user, logout } = useAuth();

  return (
    <nav className="navbar navbar-expand-lg navbar-dark bg-dark shadow-sm">
      <div className="container">
        <span className="navbar-brand fw-semibold d-flex align-items-center gap-2">
          <span className="badge bg-primary rounded-pill">PM</span>
          Product Management
        </span>

        {user && (
          <div className="d-flex align-items-center gap-3">
            <a
              href="http://localhost:8080/swagger-ui.html"
              target="_blank"
              rel="noreferrer"
              className="btn btn-outline-light btn-sm"
            >
              API Docs
            </a>
            <div className="text-light small d-none d-sm-block">
              Signed in as <strong>{user.username}</strong>
            </div>
            <button type="button" className="btn btn-danger btn-sm" onClick={logout}>
              Sign Out
            </button>
          </div>
        )}
      </div>
    </nav>
  );
}
