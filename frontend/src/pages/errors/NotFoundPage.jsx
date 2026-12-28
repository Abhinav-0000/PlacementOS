import { Link } from 'react-router-dom';
import { ArrowLeft, Compass } from 'lucide-react';
import { Button, EmptyState } from '@/components/ui';

export function NotFoundPage() {
  return (
    <div className="flex min-h-[60vh] items-center justify-center">
      <EmptyState
        icon={Compass}
        title="Page not found"
        description="The route you requested does not exist in PlacementOS."
        action={
          <Link to="/dashboard">
            <Button variant="secondary" leftIcon={ArrowLeft}>
              Back to Dashboard
            </Button>
          </Link>
        }
      />
    </div>
  );
}
