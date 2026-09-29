using Microsoft.AspNetCore.Mvc;
using System;

namespace Verbum.Api.Controllers;

[ApiController]
[Route("api/[controller]")]
public class LiveOpsController : ControllerBase
{
    [HttpGet("current-event")]
    public IActionResult GetCurrentEvent()
    {
        // Exemplo simplificado de rotação baseada na semana do ano
        int weekOfYear = DateTime.UtcNow.DayOfYear / 7;

        var currentEvent = (weekOfYear % 3) switch
        {
            0 => new { Name = "Semana da Criação", Rule = "DoubleXpGenesis", Description = "Dobro de XP nas lições de Gênesis" },
            1 => new { Name = "Semana dos Salmos", Rule = "CheapPraiseCards", Description = "Cartas de louvor custam -1 de Fé" },
            _ => new { Name = "Semana dos Profetas", Rule = "FireDamageBoost", Description = "Guerra de Clãs: +30% de dano de fogo" }
        };

        return Ok(new { success = true, activeEvent = currentEvent });
    }
}
