using Microsoft.AspNetCore.Mvc;
using System.Collections.Generic;
using System.Threading.Tasks;

namespace Verbum.Api.Controllers;

[ApiController]
[Route("api/[controller]")]
public class SyncController : ControllerBase
{
    [HttpPost("batch")]
    public async Task<IActionResult> SyncBatchOfflineData([FromBody] SyncBatchDto payload)
    {
        // Aqui resolvemos conflitos da fila IndexedDB (Outbox Pattern)
        // 1. Atualizar XP / Lições do usuário
        // 2. Salvar logs de IA
        
        return Ok(new { success = true, syncedItems = payload.Actions.Count });
    }
}

public class SyncBatchDto
{
    public string UserId { get; set; } = string.Empty;
    public List<OfflineAction> Actions { get; set; } = new();
}

public class OfflineAction
{
    public string Type { get; set; } = string.Empty;
    public string PayloadJson { get; set; } = string.Empty;
    public string Timestamp { get; set; } = string.Empty;
}
