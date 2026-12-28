import { Outlet } from 'react-router-dom';

/**
 * Phase 1 guest route guard stub.
 * Redirects signed-in users to /dashboard once Phase 2 Authentication is implemented.
 */
export function GuestRoute() {
  return <Outlet />;
}
