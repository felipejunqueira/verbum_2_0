export class ToastService {
    public static show(message: string, type: 'success' | 'error' | 'info' = 'success'): void {
        const toastId = "toast-message";
        let toast = document.getElementById(toastId);
        if (!toast) {
            toast = document.createElement("div");
            toast.id = toastId;
            toast.className = "toast";
            document.body.appendChild(toast);
        }
        
        let bgColor = "var(--gold-primary)";
        if (type === "error") bgColor = "var(--crimson)";
        else if (type === "info") bgColor = "#0284C7";

        toast.style.background = bgColor;
        toast.textContent = message;
        toast.className = "toast show";

        setTimeout(() => {
            if (toast) toast.className = "toast";
        }, 3000);
    }
}
