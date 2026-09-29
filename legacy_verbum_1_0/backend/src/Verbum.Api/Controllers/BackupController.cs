using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;

namespace Verbum.Api.Controllers
{
    [ApiController]
    [Route("api/[controller]")]
    [Authorize]
    public class BackupController : ControllerBase
    {
        private readonly string _secretKey = "verbum-secret-server-key-2026-prod"; // Em prod, viria de IConfiguration

        [HttpPost("sign")]
        public IActionResult SignBackup([FromBody] object backupPayload)
        {
            var payloadStr = JsonSerializer.Serialize(backupPayload);
            var signature = GenerateHmac(payloadStr);

            return Ok(new
            {
                Payload = backupPayload,
                Signature = signature,
                Timestamp = System.DateTime.UtcNow
            });
        }

        [HttpPost("verify-restore")]
        public IActionResult VerifyRestore([FromBody] BackupRestoreRequest request)
        {
            if (string.IsNullOrEmpty(request.Signature) || request.Payload == null)
            {
                return BadRequest(new { Message = "Backup corrompido ou ausente." });
            }

            var payloadStr = JsonSerializer.Serialize(request.Payload);
            var expectedSignature = GenerateHmac(payloadStr);

            if (expectedSignature != request.Signature)
            {
                // Anti-Cheat ativado
                return Forbid();
            }

            return Ok(new { Message = "Integridade validada com sucesso. Restaurando progresso..." });
        }

        private string GenerateHmac(string payload)
        {
            using var hmac = new HMACSHA256(Encoding.UTF8.GetBytes(_secretKey));
            var hash = hmac.ComputeHash(Encoding.UTF8.GetBytes(payload));
            return Convert.ToHexString(hash).ToLower();
        }
    }

    public class BackupRestoreRequest
    {
        public object Payload { get; set; } = null!;
        public string Signature { get; set; } = string.Empty;
    }
}
