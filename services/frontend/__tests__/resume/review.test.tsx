import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import ResumeReview from '@/components/resume/ResumeReview';
import type { ResumeAnalysis } from '@/lib/api';

const api = vi.hoisted(() => ({
  getResumeAnalysis: vi.fn(), getPreviousReview: vi.fn(), analyzeResume: vi.fn(), getResumeText: vi.fn(),
}));
vi.mock('@/lib/api', () => ({ api }));

const review: ResumeAnalysis = {
  analysisId: 'a', resumeId: 'r', userLevel: 'INTERN', targetRole: 'Backend Engineer', overallScore: 63, scoreLow: 58, scoreHigh: 68,
  atsScore: 100, atsIssues: [], sectionScores: { projects: 70 }, currentRubric: true,
  scoreParts: [{ key: 'projects', label: 'Projects', score: 70, sharePercent: 100 }, { key: 'experience', label: 'Experience', score: null, sharePercent: 0 }],
  topEdits: [{ edit: 'Say who used the scheduler', reason: 'It shows impact' }],
  bulletFeedback: [], strengths: [], improvements: [], summaryVerdict: 'A clear start.', analyzedAt: '2026-12-01T00:00:00Z',
  charactersRead: 30000, charactersTotal: 60000,
};

describe('resume review', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    api.getPreviousReview.mockResolvedValue(null);
    api.getResumeText.mockResolvedValue({ text: 'Jordan', characters: 6, checks: [] });
  });

  it('does not review anything until a level and a role are chosen', async () => {
    api.getResumeAnalysis.mockResolvedValue(null);
    api.analyzeResume.mockResolvedValue(review);
    render(<ResumeReview resumeId="r" />);

    const start = await screen.findByRole('button', { name: 'Review my resume' });
    fireEvent.click(start);
    expect(api.analyzeResume).not.toHaveBeenCalled();

    fireEvent.change(screen.getByLabelText('I am applying for'), { target: { value: 'NEW_GRAD' } });
    fireEvent.change(screen.getByLabelText('Target role'), { target: { value: 'Data Engineer' } });
    fireEvent.click(start);
    expect(api.analyzeResume).toHaveBeenCalledWith('r', 'NEW_GRAD', 'Data Engineer');
    expect(await screen.findByText('Say who used the scheduler')).toBeInTheDocument();
  });

  it('shows a range, what it means, its parts and how much was read', async () => {
    api.getResumeAnalysis.mockResolvedValue(review);
    render(<ResumeReview resumeId="r" />);

    expect(await screen.findByText('58–68')).toBeInTheDocument();
    expect(screen.getByText(/AI opinion, not a prediction of interviews/)).toBeInTheDocument();
    expect(screen.getByText(/We read the first 50% of it/)).toBeInTheDocument();
    expect(screen.getByRole('row', { name: /Experience.*Not found/ })).toBeInTheDocument();
  });

  it('treats small changes since the last version as the same', async () => {
    api.getResumeAnalysis.mockResolvedValue(review);
    api.getPreviousReview.mockResolvedValue({
      resumeName: 'old.pdf', analyzedAt: '2026-11-01T00:00:00Z', userLevel: 'INTERN', targetRole: 'Backend Engineer',
      overallScore: 60, sectionScores: { projects: 67 },
    });
    render(<ResumeReview resumeId="r" />);
    expect(await screen.findByText('about the same')).toBeInTheDocument();
  });

  it('keeps the page usable when the review fails', async () => {
    api.getResumeAnalysis.mockResolvedValue({ ...review });
    api.analyzeResume.mockRejectedValue(new Error('We could not finish this review and saved nothing.'));
    render(<ResumeReview resumeId="r" />);
    fireEvent.click(await screen.findByRole('button', { name: 'Review again' }));
    await waitFor(() => expect(screen.getByRole('alert')).toHaveTextContent('saved nothing'));
    expect(screen.getByText('58–68')).toBeInTheDocument();
  });
});
