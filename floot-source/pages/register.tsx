import React from "react";
import { Link } from "react-router-dom";
import { Wallet } from "lucide-react";
import { PasswordRegisterForm } from "../components/PasswordRegisterForm";
import { FlootLoginButton } from "../components/FlootLoginButton";
import styles from "./auth.module.css";

export default function RegisterPage() {
  return <><title>Criar conta · Nosso Financeiro</title><meta name="theme-color" content="#28634b"/><link rel="manifest" href="/manifest.json"/><link rel="apple-touch-icon" href="/_cdn/static/43dfef45-817a-4351-b1b4-613406d1091f.png"/><main className={styles.authShell}>
    <div className={styles.authBrand}><div className={styles.brandIcon}><Wallet size={21}/></div><div><strong>nosso financeiro</strong><span>Seu espaço, suas finanças</span></div></div>
    <section className={styles.authCard}>
      <div className={styles.eyebrow}>COMECE GRATUITAMENTE</div>
      <h1>Organize suas<br/>finanças em um só lugar</h1>
      <p>Crie sua conta para ter um espaço financeiro independente. Se recebeu um convite, informe o código para compartilhar o espaço de quem convidou você.</p>
      <FlootLoginButton className={styles.googleLogin} />
      <div className={styles.authDivider}><span>ou crie com seu e-mail</span></div>
      <PasswordRegisterForm/>
      <div className={styles.authLinks}>Já tem uma conta? <Link to="/login">Entrar</Link></div>
    </section>
    <footer className={styles.authFooter}>Seus dados financeiros ficam separados dos dados de outros usuários.</footer>
  </main></>;
}