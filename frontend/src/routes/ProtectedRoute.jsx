import { Outlet } from 'react-router-dom';

/**
 * Phase 1 route guard stub.
 * Enforces JWT session checks once Phase 2 Authentication is implemented.
 */
export function ProtectedRoute() {
  return <Outlet />;
}
