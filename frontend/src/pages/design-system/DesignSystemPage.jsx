import { useState } from 'react';
import {
  Search,
  Sparkles,
  Code2,
  RotateCcw,
  Briefcase,
  Gauge,
  FolderOpen,
  Bell,
  SlidersHorizontal,
} from 'lucide-react';
import {
  Badge,
  Button,
  Card,
  CardHeader,
  ConfirmDialog,
  Drawer,
  EmptyState,
  Input,
  Modal,
  ProgressBar,
  Select,
  Skeleton,
  StatCard,
  Table,
  Tabs,
  Textarea,
  ThemeToggle,
  Tooltip,
} from '@/components/ui';
import { SampleActivityChart } from '@/components/charts/SampleActivityChart';
import { useTheme, useToast } from '@/hooks';
import { TARGET_ROLES } from '@/utils/constants';

const SWATCHES = [
  { name: 'Canvas', className: 'bg-canvas', dark: '#17191D', light: '#F5F5F0' },
  { name: 'Sidebar', className: 'bg-sidebar', dark: '#1D2025', light: '#EEEFE9' },
  { name: 'Card', className: 'bg-card', dark: '#22262C', light: '#FFFFFF' },
  { name: 'Border', className: 'bg-line', dark: '#30353D', light: '#E5E5DF' },
  { name: 'Accent Sage', className: 'bg-accent', dark: '#A3B18A', light: '#718568' },
  { name: 'Dusty Blue', className: 'bg-secondary', dark: '#8297AD', light: '#71869A' },
  { name: 'Success', className: 'bg-success', dark: '#91A98A', light: '#4E6B47' },
  { name: 'Warning', className: 'bg-warning', dark: '#C5A477', light: '#8A6529' },
  { name: 'Error', className: 'bg-danger', dark: '#C58E8E', light: '#9E4747' },
];

const DEMO_TABLE_ROWS = [
  { id: 1, title: 'Two Sum', topic: 'Arrays & Hash Table', outcome: 'INDEPENDENT', confidence: '5/5', nextRev: '14d' },
  { id: 2, title: 'LRU Cache', topic: 'Design / Linked List', outcome: 'HINT_USED', confidence: '3/5', nextRev: '2d' },
  { id: 3, title: 'Course Schedule II', topic: 'Graphs / Topo Sort', outcome: 'EDITORIAL', confidence: '2/5', nextRev: 'Today' },
];

const TABLE_COLUMNS = [
  { key: 'title', label: 'Problem' },
  { key: 'topic', label: 'Topic', cellClassName: 'text-ink-secondary' },
  {
    key: 'outcome',
    label: 'Outcome',
    render: (row) => {
      const tone =
        row.outcome === 'INDEPENDENT'
          ? 'success'
          : row.outcome === 'HINT_USED'
            ? 'warning'
            : 'danger';
      return (
        <Badge tone={tone} dot>
          {row.outcome.replace('_', ' ')}
        </Badge>
      );
    },
  },
  { key: 'confidence', label: 'Confidence', mono: true, align: 'right' },
  { key: 'nextRev', label: 'Next Review', mono: true, align: 'right' },
];

export function DesignSystemPage() {
  const { isDark } = useTheme();
  const { toast } = useToast();

  const [activeTab, setActiveTab] = useState('components');
  const [modalOpen, setModalOpen] = useState(false);
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [role, setRole] = useState('JAVA_BACKEND');

  return (
    <div className="space-y-6 pb-8">
      <div className="flex flex-wrap items-end justify-between gap-4 border-b border-line pb-5">
        <div>
          <Badge tone="accent" dot className="mb-2">
            Midnight Slate · v1.0
          </Badge>
          <h2 className="font-heading text-2xl font-semibold tracking-tight text-ink">
            Design System & Component Foundation
          </h2>
          <p className="mt-1 max-w-2xl text-sm text-ink-secondary">
            Calm, border-driven UI primitives supporting accessible Dark and Light themes.
            Metrics and demo rows below illustrate visual styling only.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <ThemeToggle />
          <Button
            variant="secondary"
            size="sm"
            leftIcon={Bell}
            onClick={() =>
              toast({
                tone: 'success',
                title: 'Theme & tokens active',
                description: `Currently previewing Midnight Slate (${isDark ? 'Dark' : 'Light'}).`,
              })
            }
          >
            Trigger Toast
          </Button>
        </div>
      </div>

      <Tabs
        activeTab={activeTab}
        onChange={setActiveTab}
        tabs={[
          { id: 'components', label: 'Primitives', icon: SlidersHorizontal },
          { id: 'tokens', label: 'Tokens & Type', icon: Sparkles },
          { id: 'data', label: 'Data & Charts', icon: Gauge, count: 3 },
        ]}
      />

      {activeTab === 'tokens' && (
        <div className="space-y-6">
          <Card>
            <CardHeader
              title="Color Palette"
              description="Brand hexes preserved; light-mode semantic text colors tuned for WCAG AA contrast (≥ 4.5:1)."
            />
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-5">
              {SWATCHES.map((swatch) => (
                <div
                  key={swatch.name}
                  className="overflow-hidden rounded-control border border-line bg-elevated"
                >
                  <div className={`h-14 w-full border-b border-line ${swatch.className}`} />
                  <div className="px-2.5 py-2">
                    <p className="text-xs font-medium text-ink">{swatch.name}</p>
                    <p className="font-metric text-[11px] text-ink-secondary">
                      {isDark ? swatch.dark : swatch.light}
                    </p>
                  </div>
                </div>
              ))}
            </div>
          </Card>

          <Card>
            <CardHeader
              title="Typography Scale"
              description="Geist for headings, Inter for readable UI copy, Geist Mono with tabular numerals for metrics."
            />
            <div className="space-y-4">
              <div className="flex flex-wrap items-baseline justify-between gap-2 border-b border-line pb-3">
                <span className="font-heading text-2xl font-semibold text-ink">
                  Prepare Smarter. Prove Your Skills.
                </span>
                <span className="font-metric text-xs text-ink-secondary">Geist · 24px / 600</span>
              </div>
              <div className="flex flex-wrap items-baseline justify-between gap-2 border-b border-line pb-3">
                <span className="text-sm text-ink-secondary">
                  Clean, low-noise body text designed for long study sessions, journals, and interview reviews.
                </span>
                <span className="font-metric text-xs text-ink-secondary">Inter · 14px / 400</span>
              </div>
              <div className="flex flex-wrap items-baseline justify-between gap-2">
                <span className="font-metric text-xl font-semibold text-ink">
                  78.4% · 142 Solved · 14d Interval
                </span>
                <span className="font-metric text-xs text-ink-secondary">Geist Mono · tabular-nums</span>
              </div>
            </div>
          </Card>
        </div>
      )}

      {activeTab === 'components' && (
        <div className="grid gap-6 lg:grid-cols-2">
          <Card>
            <CardHeader title="Buttons & Badges" description="Restrained hierarchy with accessible contrast." />
            <div className="space-y-4">
              <div className="flex flex-wrap items-center gap-2">
                <Button variant="primary">Primary Action</Button>
                <Button variant="secondary">Secondary</Button>
                <Button variant="outline">Outline</Button>
                <Button variant="ghost">Ghost</Button>
                <Button variant="danger">Delete</Button>
                <Button variant="primary" loading>
                  Saving
                </Button>
              </div>
              <div className="flex flex-wrap items-center gap-2 border-t border-line pt-4">
                <Badge tone="neutral">Neutral</Badge>
                <Badge tone="accent" dot>
                  Sage Accent
                </Badge>
                <Badge tone="secondary" dot>
                  Dusty Blue
                </Badge>
                <Badge tone="success" dot>
                  Independent
                </Badge>
                <Badge tone="warning" dot>
                  Hint Used
                </Badge>
                <Badge tone="danger" dot>
                  Overdue
                </Badge>
              </div>
            </div>
          </Card>

          <Card>
            <CardHeader title="Form Controls" description="Consistent height, borders, and focus rings." />
            <div className="grid gap-3 sm:grid-cols-2">
              <Input
                label="Search problems"
                placeholder="e.g. LRU Cache"
                leftIcon={Search}
              />
              <Select
                label="Target role"
                value={role}
                onChange={(e) => setRole(e.target.value)}
                options={TARGET_ROLES}
              />
              <div className="sm:col-span-2">
                <Textarea
                  label="Approach journal"
                  rows={2}
                  placeholder="Summarize your core intuition and time complexity..."
                  helperText="Supports clean keyboard focus and validation error states."
                />
              </div>
            </div>
          </Card>

          <Card>
            <CardHeader title="Overlays & Feedback" description="Accessible dialogs, drawers, tooltips, and skeletons." />
            <div className="space-y-4">
              <div className="flex flex-wrap items-center gap-2">
                <Button variant="secondary" size="sm" onClick={() => setModalOpen(true)}>
                  Open Modal
                </Button>
                <Button variant="secondary" size="sm" onClick={() => setDrawerOpen(true)}>
                  Open Drawer
                </Button>
                <Button variant="danger" size="sm" onClick={() => setConfirmOpen(true)}>
                  Confirm Dialog
                </Button>
                <Tooltip content="Keyboard accessible tooltip">
                  <Button variant="ghost" size="sm">
                    Hover Tooltip
                  </Button>
                </Tooltip>
              </div>
              <div className="space-y-2 border-t border-line pt-4">
                <p className="text-[11px] font-medium uppercase tracking-wider text-ink-secondary">
                  Loading Skeletons
                </p>
                <Skeleton className="h-4 w-3/4" />
                <Skeleton className="h-4 w-1/2" />
              </div>
            </div>
          </Card>

          <Card>
            <CardHeader title="Progress & Empty States" description="Explainable readiness indicators." />
            <div className="space-y-3">
              <ProgressBar label="Java Backend Readiness" value={76} tone="accent" />
              <ProgressBar label="DSA Independent Recall" value={62} tone="secondary" />
              <ProgressBar label="Revision Health" value={88} tone="success" />
              <ProgressBar label="System Design Coverage" value={38} tone="warning" />
            </div>
            <EmptyState
              className="mt-4 py-6"
              icon={FolderOpen}
              title="No items yet"
              description="Empty states guide students straight to their next meaningful action."
            />
          </Card>
        </div>
      )}

      {activeTab === 'data' && (
        <div className="space-y-6">
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard label="DSA Solved (Demo)" value="142" delta="+8 this wk" deltaTone="positive" icon={Code2} />
            <StatCard label="Due Revisions (Demo)" value="6" delta="2 overdue" deltaTone="negative" icon={RotateCcw} />
            <StatCard label="Active Jobs (Demo)" value="14" delta="3 interviewing" deltaTone="neutral" icon={Briefcase} />
            <StatCard label="Readiness (Demo)" value="74%" delta="+4.2%" deltaTone="positive" icon={Gauge} />
          </div>

          <Card>
            <CardHeader
              title="Weekly Activity Chart (Recharts Preview)"
              description="Colors dynamically bind to Midnight Slate CSS variables across dark & light modes."
            />
            <SampleActivityChart />
          </Card>

          <Table columns={TABLE_COLUMNS} rows={DEMO_TABLE_ROWS} />
        </div>
      )}

      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title="Sample Modal Dialog"
        description="Press Escape or click the backdrop to close."
        footer={
          <>
            <Button variant="ghost" onClick={() => setModalOpen(false)}>
              Cancel
            </Button>
            <Button
              onClick={() => {
                setModalOpen(false);
                toast({ tone: 'info', title: 'Action acknowledged' });
              }}
            >
              Save Changes
            </Button>
          </>
        }
      >
        <p className="text-sm text-ink-secondary">
          Modals keep focus crisp with subtle border contrast and zero excessive shadows.
        </p>
      </Modal>

      <Drawer
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        title="Skill Evidence Drawer"
        description="Preview of the side panel pattern used across DSA journals & Skill Graph drill-downs."
        footer={
          <Button variant="secondary" onClick={() => setDrawerOpen(false)}>
            Close
          </Button>
        }
      >
        <div className="space-y-4">
          <ProgressBar label="Evidence Confidence (Demo)" value={82} tone="success" />
          <div className="rounded-control border border-line bg-elevated p-3 text-xs text-ink-secondary">
            Side drawers preserve table/graph context while exposing deep evidence details.
          </div>
        </div>
      </Drawer>

      <ConfirmDialog
        open={confirmOpen}
        onClose={() => setConfirmOpen(false)}
        destructive
        title="Delete record?"
        description="This preview confirms how destructive actions communicate risk cleanly."
        confirmLabel="Confirm Delete"
        onConfirm={() => {
          setConfirmOpen(false);
          toast({ tone: 'warning', title: 'Demo confirmation closed' });
        }}
      />
    </div>
  );
}
