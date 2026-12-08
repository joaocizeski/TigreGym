"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { useDispatch, useSelector } from "react-redux";
import { alterarMinhaSenha } from "@/app/services/authService";
import { logout } from "@/app/redux/slices/authSlice";
import { RootState } from "@/app/redux/store";

export default function AlterarSenha() {
  const router = useRouter();
  const dispatch = useDispatch();
  const usuario = useSelector((s: RootState) => s.auth.usuario);
  const [atual, setAtual] = useState("");
  const [nova, setNova] = useState("");
  const [confirmacao, setConfirmacao] = useState("");
  const [erro, setErro] = useState("");
  const [salvando, setSalvando] = useState(false);
  const voltar = usuario?.role === "ROLE_ALUNO" ? "/portal/aluno" : "/home";

  const salvar = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setErro("");
    if (nova !== confirmacao) { setErro("As senhas não coincidem."); return; }
    setSalvando(true);
    try {
      await alterarMinhaSenha(atual, nova);
      dispatch(logout());
      alert("Senha alterada! Entre novamente com a nova senha.");
      router.replace("/login");
    } catch (e) {
      const dados = (e as { response?: { data?: unknown } }).response?.data;
      setErro(typeof dados === "string" ? dados : "Não foi possível alterar a senha.");
    } finally {
      setSalvando(false);
    }
  };

  if (!usuario) {
    return <main className="min-h-screen bg-[#070707] p-10 text-white">
      Faça login para alterar sua senha. <Link href="/login" className="text-yellow-400">Entrar</Link>
    </main>;
  }

  return (
    <main className="flex min-h-screen items-center justify-center bg-[#070707] px-5 py-12 text-white">
      <div className="w-full max-w-md rounded-2xl border border-zinc-800 bg-zinc-950 p-8">
        <p className="text-xs font-black tracking-[3px] text-yellow-400">TIGREGYM</p>
        <h1 className="mt-3 text-3xl font-black">Alterar minha senha</h1>
        <p className="mt-3 text-sm text-zinc-400">Confirme sua senha atual e crie outra com pelo menos 8 caracteres.</p>
        <form onSubmit={salvar} className="mt-6 space-y-4">
          {[
            ["Senha atual", atual, setAtual, "current-password"],
            ["Nova senha", nova, setNova, "new-password"],
            ["Confirmar nova senha", confirmacao, setConfirmacao, "new-password"]
          ].map(([titulo, valor, atualizar, completar]) => (
            <label key={titulo as string} className="block space-y-2 text-sm">
              <span>{titulo as string}</span>
              <input type="password" minLength={titulo === "Senha atual" ? undefined : 8}
                maxLength={titulo === "Senha atual" ? undefined : 72} required
                autoComplete={completar as string} value={valor as string}
                onChange={e => (atualizar as (valor: string) => void)(e.target.value)}
                className="w-full rounded-lg border border-zinc-700 bg-zinc-900 px-4 py-3 outline-none focus:border-yellow-400" />
            </label>
          ))}
          {erro && <p role="alert" className="text-sm text-red-400">{erro}</p>}
          <button disabled={salvando} className="w-full rounded-lg bg-yellow-400 px-4 py-3 font-bold text-black disabled:opacity-50">
            {salvando ? "Salvando..." : "Salvar nova senha"}
          </button>
        </form>
        <Link href={voltar} className="mt-6 inline-block text-sm font-semibold text-yellow-400">← Voltar para minha conta</Link>
      </div>
    </main>
  );
}
