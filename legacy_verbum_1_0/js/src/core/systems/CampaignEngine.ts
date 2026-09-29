export interface CampaignNode {
    id: string;
    type: 'Combat' | 'Story' | 'Rest';
    title: string;
    description: string;
    isCompleted: boolean;
    nextNodes: string[];
}

export class CampaignEngine {
    private activeCampaignId: string = "";
    private nodes: Map<string, CampaignNode> = new Map();
    private currentNodeId: string = "";

    public loadExodusCampaign() {
        this.activeCampaignId = "exodus";
        this.nodes.set("node_1", {
            id: "node_1", type: "Story", title: "A Sarça Ardente",
            description: "Você ouve a voz no Monte Horebe. Escolha seu caminho de fé.",
            isCompleted: false, nextNodes: ["node_2_combat"]
        });
        
        this.nodes.set("node_2_combat", {
            id: "node_2_combat", type: "Combat", title: "Enfrentando Faraó",
            description: "O coração do Faraó endureceu. Prepare-se para o duelo de Cartas.",
            isCompleted: false, nextNodes: ["node_3_rest", "node_3_red_sea"]
        });

        this.currentNodeId = "node_1";
    }

    public getCurrentNode(): CampaignNode | null {
        return this.nodes.get(this.currentNodeId) || null;
    }

    public completeCurrentNode(nextNodeChoice: string): boolean {
        const current = this.getCurrentNode();
        if (current && current.nextNodes.includes(nextNodeChoice)) {
            current.isCompleted = true;
            this.currentNodeId = nextNodeChoice;
            return true;
        }
        return false;
    }
}
