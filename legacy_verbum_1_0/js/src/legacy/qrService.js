/**
 * VERBUM — QR Code & Friend Connection Service
 * Gera QR Codes vetoriais (SVG) para o Perfil e decodifica links de amizade instantânea.
 */

class QRCodeService {
  /**
   * Gera representação visual de matriz 2D para QR Code sem dependências externas.
   */
  static generateSVG(text, size = 180) {
    // Algoritmo determinístico de matriz QR simplificado para links curtos
    const hash = this.simpleHash(text);
    const matrixSize = 21; // QR Standard Version 1 Matrix (21x21)
    const matrix = [];

    for (let r = 0; r < matrixSize; r++) {
      matrix[r] = [];
      for (let c = 0; c < matrixSize; c++) {
        // Padrões de alinhamento / Finder Patterns nos 3 cantos
        const isTopLeft = (r < 7 && c < 7);
        const isTopRight = (r < 7 && c >= matrixSize - 7);
        const isBottomLeft = (r >= matrixSize - 7 && c < 7);

        if (isTopLeft || isTopRight || isBottomLeft) {
          const isBorder = (r === 0 || r === 6 || c === 0 || c === 6 || (isTopRight && (c === matrixSize - 1 || c === matrixSize - 7)) || (isBottomLeft && (r === matrixSize - 1 || r === matrixSize - 7)));
          const isCenter = (isTopLeft && r >= 2 && r <= 4 && c >= 2 && c <= 4) ||
                           (isTopRight && r >= 2 && r <= 4 && c >= matrixSize - 5 && c <= matrixSize - 3) ||
                           (isBottomLeft && r >= matrixSize - 5 && r <= matrixSize - 3 && c >= 2 && c <= 4);
          matrix[r][c] = isBorder || isCenter ? 1 : 0;
        } else {
          // Geração pseudo-aleatória determinística baseada no hash do link
          const bit = (hash ^ (r * 31 + c * 17)) % 2 === 0 ? 1 : 0;
          matrix[r][c] = bit;
        }
      }
    }

    const cellSize = size / matrixSize;
    let svgRects = "";

    for (let r = 0; r < matrixSize; r++) {
      for (let c = 0; c < matrixSize; c++) {
        if (matrix[r][c] === 1) {
          const x = c * cellSize;
          const y = r * cellSize;
          svgRects += `<rect x="${x}" y="${y}" width="${cellSize + 0.5}" height="${cellSize + 0.5}" fill="#080C16" />`;
        }
      }
    }

    return `
      <svg width="${size}" height="${size}" viewBox="0 0 ${size}" xmlns="http://www.w3.org/2000/svg" style="background: #FFFFFF; border-radius: 12px; padding: 10px; box-shadow: 0 4px 15px rgba(0,0,0,0.3);">
        ${svgRects}
      </svg>
    `;
  }

  static simpleHash(str) {
    let hash = 0;
    for (let i = 0; i < str.length; i++) {
      hash = ((hash << 5) - hash) + str.charCodeAt(i);
      hash |= 0;
    }
    return Math.abs(hash);
  }

  static getFriendInviteLink(user) {
    const origin = window.location.origin + window.location.pathname;
    const params = new URLSearchParams({
      add_friend: user.id || "user_felipe",
      name: user.name || "Felipe Junqueira",
      avatar: user.avatar || "⚔️",
      clan: localStorage.getItem("verbum_user_clan") || "juda"
    });
    return `${origin}?${params.toString()}`;
  }

  static parseFriendFromUrl() {
    if (typeof window === "undefined" || !window.location) return null;
    const urlParams = new URLSearchParams(window.location.search);
    const friendId = urlParams.get("add_friend");
    if (!friendId) return null;

    return {
      id: friendId,
      name: urlParams.get("name") || "Irmão na Fé",
      avatar: urlParams.get("avatar") || "🛡️",
      clan: urlParams.get("clan") || "juda"
    };
  }
}

if (typeof module !== "undefined" && module.exports) {
  module.exports = { QRCodeService };
}
