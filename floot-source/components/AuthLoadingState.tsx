import React from "react";
import { Skeleton } from "./Skeleton";
import { Wallet, ShieldCheck } from "lucide-react";
import styles from "./AuthLoadingState.module.css";

interface AuthLoadingStateProps {
  title?: string;
  className?: string;
}

export const AuthLoadingState: React.FC<AuthLoadingStateProps> = ({
  title = "Authenticating...",
  className,
}) => {
  return (
    <div className={`${styles.container} ${className || ""}`}>
      <div className={styles.content}>
        <header className={styles.header}>
          <div className={styles.brandIcon}><Wallet size={22} /></div>
          <div className={styles.brandText}>
            <strong>Nosso Financeiro</strong>
            <span>Seu controle financeiro compartilhado</span>
          </div>
        </header>

        <section className={styles.welcome}>
          <span className={styles.eyebrow}><ShieldCheck size={14} /> ACESSO SEGURO</span>
          <h2>Estamos preparando tudo</h2>
          <p>{title === "Authenticating" || title === "Authenticating..." ? "Reconectando sua sessão com segurança…" : title}</p>
        </section>

        <div className={styles.previewCard}>
          <Skeleton className={styles.shortLine} />
          <Skeleton className={styles.amountLine} />
          <div className={styles.cardFooter}>
            <Skeleton className={styles.footerLine} />
            <Skeleton className={styles.footerLineSmall} />
          </div>
        </div>

        <div className={styles.chatPreview}>
          <div className={styles.assistantBubble}>
            <Skeleton className={styles.messageLine} />
            <Skeleton className={styles.messageLineShort} />
          </div>
          <div className={styles.userBubble}><Skeleton className={styles.userMessageLine} /></div>
          <div className={styles.composer}><span>Preparando sua conversa…</span><span className={styles.composerDot} /></div>
        </div>
      </div>
    </div>
  );
};