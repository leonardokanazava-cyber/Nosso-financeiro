import React, { useState } from "react";
import { useNavigate } from "react-router-dom";
import * as z from "zod";
import {
  Form, FormControl, FormItem, FormLabel, FormMessage, FormDescription, useForm,
} from "./Form";
import { Input } from "./Input";
import { Button } from "./Button";
import { Spinner } from "./Spinner";
import styles from "./PasswordRegisterForm.module.css";
import { useAuth } from "../helpers/useAuth";
import { schema, postRegister } from "../endpoints/auth/register_with_password_POST.schema";

export type RegisterFormData = z.infer<typeof schema>;
interface PasswordRegisterFormProps {
  className?: string;
  defaultValues?: Partial<RegisterFormData>;
}

export const PasswordRegisterForm: React.FC<PasswordRegisterFormProps> = ({ className, defaultValues }) => {
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const { onLogin } = useAuth();
  const navigate = useNavigate();
  const form = useForm({
    schema,
    defaultValues: defaultValues || { email: "", password: "", displayName: "", inviteCode: "" },
  });

  const handleSubmit = async (data: z.infer<typeof schema>) => {
    setError(null);
    setIsLoading(true);
    try {
      const result = await postRegister(data);
      onLogin(result.user);
      navigate("/");
    } catch (err) {
      setError(err instanceof Error ? err.message : "Não foi possível criar sua conta.");
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <Form {...form}>
      {error && <div className={styles.errorMessage}>{error}</div>}
      <form onSubmit={form.handleSubmit((data) => handleSubmit(data as z.infer<typeof schema>))} className={`${styles.form} ${className || ""}`}>
        <FormItem name="displayName">
          <FormLabel>Seu nome</FormLabel>
          <FormControl>
            <Input id="register-display-name" placeholder="Como podemos chamar você?" value={form.values.displayName || ""} onChange={(e) => form.setValues((prev: any) => ({ ...prev, displayName: e.target.value }))}/>
          </FormControl>
          <FormDescription>Esse nome aparecerá no seu espaço financeiro.</FormDescription>
          <FormMessage/>
        </FormItem>
        <FormItem name="email">
          <FormLabel>E-mail</FormLabel>
          <FormControl>
            <Input placeholder="voce@email.com" value={form.values.email || ""} onChange={(e) => form.setValues((prev: any) => ({ ...prev, email: e.target.value }))}/>
          </FormControl>
          <FormMessage/>
        </FormItem>
        <FormItem name="inviteCode">
          <FormLabel>Código de convite (opcional)</FormLabel>
          <FormControl>
            <Input placeholder="Cole o código se alguém convidou você" autoComplete="off" value={form.values.inviteCode || ""} onChange={(e) => form.setValues((prev: any) => ({ ...prev, inviteCode: e.target.value.trim() }))}/>
          </FormControl>
          <FormDescription>Sem código, você cria um espaço financeiro só seu. Com código, entra no espaço de quem convidou você.</FormDescription>
          <FormMessage/>
        </FormItem>
        <FormItem name="password">
          <FormLabel>Senha</FormLabel>
          <FormControl>
            <Input type="password" placeholder="Mínimo de 8 caracteres" value={form.values.password || ""} onChange={(e) => form.setValues((prev: any) => ({ ...prev, password: e.target.value }))}/>
          </FormControl>
          <FormDescription>Use pelo menos 8 caracteres.</FormDescription>
          <FormMessage/>
        </FormItem>
        <Button type="submit" disabled={isLoading} className={styles.submitButton}>
          {isLoading ? <><Spinner size="sm"/> Criando seu espaço...</> : "Criar minha conta"}
        </Button>
      </form>
    </Form>
  );
};