import {
  Briefcase,
  CheckCircle2,
  FolderGit2,
  GraduationCap,
  Info,
  Lightbulb,
  Sparkles,
  XCircle,
} from 'lucide-react';
import { Badge, Card, CardHeader } from '@/components/ui';
import { formatDateTime } from '@/utils/revisionConstants';
import { MatchScoreChart } from './MatchScoreChart';

const DEFAULT_DISCLAIMER =
  'This percentage measures deterministic skill-keyword overlap between the extracted resume text and job description. It is not an official ATS score or a guarantee of interview selection.';

function getScoreTone(score) {
  if (score >= 75) return 'success';
  if (score >= 45) return 'warning';
  return 'danger';
}

function SectionLines({ icon, title, items = [] }) {
  const Icon = icon;
  if (!items.length) return null;

  return (
    <div className="space-y-2">
      <div className="flex items-center gap-1.5 text-xs font-semibold text-ink">
        <Icon aria-hidden="true" className="h-3.5 w-3.5 text-accent-text" />
        <span>{title}</span>
      </div>
      <ul className="space-y-1.5">
        {items.map((line, index) => (
          <li
            key={`${title}-${index}`}
            className="rounded-control border border-line bg-elevated/50 px-3 py-2 text-xs leading-relaxed text-ink-secondary"
          >
            {line}
          </li>
        ))}
      </ul>
    </div>
  );
}

export function AnalysisResultView({ analysis }) {
  if (!analysis) return null;

  const matchedSkills = analysis.matchedSkills || [];
  const missingSkills = analysis.missingSkills || [];
  const resumeSkills = analysis.resumeSkills || [];
  const jobSkills = analysis.jobSkills || [];
  const strengths = analysis.strengths || [];
  const recommendations = analysis.recommendations || [];
  const projectHighlights = analysis.projectHighlights || [];
  const educationHighlights = analysis.educationHighlights || [];
  const experienceHighlights = analysis.experienceHighlights || [];
  const hasHighlights =
    projectHighlights.length > 0 ||
    educationHighlights.length > 0 ||
    experienceHighlights.length > 0;

  const score = Number(analysis.matchScore ?? 0);
  const roleLabel = analysis.jobTitle || 'Target Role Analysis';

  return (
    <div className="space-y-4">
      <Card>
        <CardHeader
          title={roleLabel}
          description={[
            analysis.companyName || null,
            analysis.resumeLabel || analysis.resumeFilename || null,
            formatDateTime(analysis.createdAt),
          ]
            .filter(Boolean)
            .join(' · ')}
          action={<Badge tone={getScoreTone(score)}>{Math.round(score)}% skill overlap</Badge>}
        />

        <div className="flex flex-col items-center gap-5 sm:flex-row sm:items-start">
          <MatchScoreChart score={score} size={152} />

          <div className="w-full flex-1 space-y-4">
            <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-4">
              <div className="rounded-control border border-line bg-elevated/60 p-2.5 text-center">
                <p className="font-metric text-lg font-semibold text-success">
                  {matchedSkills.length}
                </p>
                <p className="text-[11px] text-ink-secondary">Matched</p>
              </div>
              <div className="rounded-control border border-line bg-elevated/60 p-2.5 text-center">
                <p className="font-metric text-lg font-semibold text-danger">
                  {missingSkills.length}
                </p>
                <p className="text-[11px] text-ink-secondary">Missing</p>
              </div>
              <div className="rounded-control border border-line bg-elevated/60 p-2.5 text-center">
                <p className="font-metric text-lg font-semibold text-ink">
                  {jobSkills.length}
                </p>
                <p className="text-[11px] text-ink-secondary">JD Skills</p>
              </div>
              <div className="rounded-control border border-line bg-elevated/60 p-2.5 text-center">
                <p className="font-metric text-lg font-semibold text-ink">
                  {resumeSkills.length}
                </p>
                <p className="text-[11px] text-ink-secondary">Resume Skills</p>
              </div>
            </div>

            {analysis.explanation && (
              <p className="text-sm leading-relaxed text-ink">{analysis.explanation}</p>
            )}

            <div className="flex items-start gap-2 rounded-control border border-secondary/30 bg-secondary/10 px-3 py-2.5 text-xs leading-relaxed text-secondary-text">
              <Info aria-hidden="true" className="mt-0.5 h-3.5 w-3.5 shrink-0" />
              <span>{analysis.scoreDisclaimer || DEFAULT_DISCLAIMER}</span>
            </div>
          </div>
        </div>
      </Card>

      <div className="grid gap-4 md:grid-cols-2">
        <Card>
          <CardHeader
            title="Matched Skills"
            description="Canonical skills detected in both your resume and the job description."
            action={
              <span className="inline-flex items-center gap-1 font-metric text-xs text-success">
                <CheckCircle2 aria-hidden="true" className="h-3.5 w-3.5" />
                {matchedSkills.length}
              </span>
            }
          />
          {matchedSkills.length > 0 ? (
            <div className="flex flex-wrap gap-1.5">
              {matchedSkills.map((skill) => (
                <Badge key={skill} tone="success">
                  {skill}
                </Badge>
              ))}
            </div>
          ) : (
            <p className="text-xs text-ink-secondary">
              No overlapping skills were detected between this resume and the job description.
            </p>
          )}
        </Card>

        <Card>
          <CardHeader
            title="Missing Skills"
            description="Skills mentioned in the job description that were not found in your resume."
            action={
              <span className="inline-flex items-center gap-1 font-metric text-xs text-danger">
                <XCircle aria-hidden="true" className="h-3.5 w-3.5" />
                {missingSkills.length}
              </span>
            }
          />
          {missingSkills.length > 0 ? (
            <div className="flex flex-wrap gap-1.5">
              {missingSkills.map((skill) => (
                <Badge key={skill} tone="danger">
                  {skill}
                </Badge>
              ))}
            </div>
          ) : (
            <p className="text-xs text-ink-secondary">
              {jobSkills.length === 0
                ? 'No cataloged technical skills were detected in this job description.'
                : 'Every detected skill in this job description appears in your resume.'}
            </p>
          )}
        </Card>
      </div>

      <div className="grid gap-4 md:grid-cols-2">
        <Card>
          <CardHeader
            title="Strengths"
            description="Signals already working well in your resume for this role."
            action={<Sparkles aria-hidden="true" className="h-4 w-4 text-accent-text" />}
          />
          {strengths.length > 0 ? (
            <ul className="space-y-2">
              {strengths.map((item, idx) => (
                <li key={`strength-${idx}`} className="flex items-start gap-2 text-xs leading-relaxed text-ink">
                  <CheckCircle2 aria-hidden="true" className="mt-0.5 h-3.5 w-3.5 shrink-0 text-success" />
                  <span>{item}</span>
                </li>
              ))}
            </ul>
          ) : (
            <p className="text-xs text-ink-secondary">
              No specific strengths highlighted for this comparison.
            </p>
          )}
        </Card>

        <Card>
          <CardHeader
            title="Improvement Recommendations"
            description="Actionable edits grounded only in your detected skills and gaps."
            action={<Lightbulb aria-hidden="true" className="h-4 w-4 text-warning" />}
          />
          {recommendations.length > 0 ? (
            <ul className="space-y-2">
              {recommendations.map((item, idx) => (
                <li key={`rec-${idx}`} className="flex items-start gap-2.5 text-xs leading-relaxed text-ink">
                  <span
                    aria-hidden="true"
                    className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-warning"
                  />
                  <span>{item}</span>
                </li>
              ))}
            </ul>
          ) : (
            <p className="text-xs text-ink-secondary">
              No extra recommendations generated for this analysis.
            </p>
          )}
        </Card>
      </div>

      {hasHighlights && (
        <Card>
          <CardHeader
            title="Extracted Resume Highlights"
            description="Key sections identified directly from the uploaded PDF."
          />
          <div className="grid gap-4 lg:grid-cols-3">
            <SectionLines icon={FolderGit2} title="Projects" items={projectHighlights} />
            <SectionLines icon={GraduationCap} title="Education" items={educationHighlights} />
            <SectionLines icon={Briefcase} title="Experience" items={experienceHighlights} />
          </div>
        </Card>
      )}
    </div>
  );
}
