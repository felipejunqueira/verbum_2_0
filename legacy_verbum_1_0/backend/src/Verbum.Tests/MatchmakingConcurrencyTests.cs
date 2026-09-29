using System;
using System.Collections.Concurrent;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using Xunit;
using Verbum.Application.Services;

namespace Verbum.Tests
{
    public class MatchmakingConcurrencyTests
    {
        [Fact]
        public void MatchmakingQueue_Should_Handle_50_Concurrent_Players()
        {
            // Arrange
            var queue = new MatchmakingQueue();
            var players = Enumerable.Range(1, 50).Select(i => $"Player_{i}").ToList();

            // Act
            Parallel.ForEach(players, player =>
            {
                queue.Enqueue(new PlayerQueueItem { UserId = player });
            });

            // Assert
            var allQueued = new List<string>();
            while (queue.TryDequeue(out var p))
            {
                allQueued.Add(p.UserId);
            }

            Assert.Equal(50, allQueued.Count);
        }
    }
}
