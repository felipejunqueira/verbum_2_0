using System.Threading.Tasks;

namespace Verbum.Application.Interfaces;

public class EvaluationResult
{
    public double Score { get; set; }
    public string FeedbackTitle { get; set; } = string.Empty;
    public string FeedbackText { get; set; } = string.Empty;
}

public interface IAiEvaluator
{
    Task<EvaluationResult> EvaluateAnswerAsync(string studentAnswer, string expectedConcepts);
}
