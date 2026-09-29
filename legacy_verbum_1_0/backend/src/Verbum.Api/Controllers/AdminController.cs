using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace Verbum.Api.Controllers
{
    [ApiController]
    [Route("api/[controller]")]
    [Authorize(Roles = "Admin")]
    public class AdminController : ControllerBase
    {
        [HttpGet("metrics")]
        public IActionResult GetMetrics()
        {
            // Placeholder para DAU/MAU e Telemetria
            return Ok(new
            {
                Dau = 1250,
                Mau = 45000,
                AvgAiLatencyMs = 320,
                TribesDistribution = new
                {
                    Juda = 30,
                    Benjamim = 15,
                    Levitas = 55
                }
            });
        }

        [HttpPost("raid/trigger")]
        public IActionResult TriggerWorldRaid([FromBody] RaidTriggerRequest request)
        {
            // Aqui conectaríamos ao SignalR Hub para disparar a Raid
            // _hubContext.Clients.All.SendAsync("WorldRaidStarted", request.BossId);
            return Ok(new { Message = $"Raid {request.BossId} disparada globalmente!" });
        }

        [HttpPost("ban")]
        public IActionResult BanUser([FromBody] BanUserRequest request)
        {
            return Ok(new { Message = $"Usuário {request.UserId} banido permanentemente." });
        }
    }

    public class RaidTriggerRequest
    {
        public string BossId { get; set; } = string.Empty;
    }

    public class BanUserRequest
    {
        public string UserId { get; set; } = string.Empty;
    }
}
