import React from "react";
import { Link } from "react-router-dom";
import { Wallet, ShieldCheck } from "lucide-react";
import { PasswordLoginForm } from "../components/PasswordLoginForm";
import { FlootLoginButton } from "../components/FlootLoginButton";
import styles from "./auth.module.css";

export default function LoginPage() {
  return <><title>Entrar · Nosso Financeiro</title><meta name="theme-color" content="#28634b"/><link rel="manifest" href="/manifest.json"/><link rel="apple-touch-icon" href="/_cdn/static/43dfef45-817a-4351-b1b4-613406d1091f.png"/><main className={styles.authShell}>
    <div className={styles.authBrand}><div className={styles.brandIcon}><Wallet size={21}/></div><div><strong>nosso financeiro</strong><span>Seu espaço financeiro</span></div></div>
    <section className={styles.authCard}>
      <div className={styles.eyebrow}>BEM-VINDOS DE VOLTA</div>
      <h1>Vamos cuidar<br/>do dinheiro?</h1>
      <p>Entre no espaço financeiro da família para registrar movimentações e acompanhar tudo em conjunto.</p>
      <FlootLoginButton className={styles.googleLogin} />
      <div className={styles.authDivider}><span>ou entre com seu e-mail</span></div>
      <PasswordLoginForm />
      <div className={styles.authFoot}><ShieldCheck size={14}/> Acesso privado e protegido</div>
      <div className={styles.authLinks}>Ainda não tem acesso? <Link to="/register">Criar conta</Link></div>
    </section>
    <footer className={styles.authFooter}>Um espaço compartilhado, com as finanças de cada um organizadas.</footer>
  </main></>;
}