using System.Threading.Tasks;
using Verbum.Domain.Entities;

namespace Verbum.Application.Interfaces;

public interface IDiscipleRepository
{
    Task<Disciple?> GetByIdAsync(string id);
    Task<Disciple?> GetByHandleAsync(string handle);
    Task AddAsync(Disciple disciple);
    Task UpdateAsync(Disciple disciple);
}
