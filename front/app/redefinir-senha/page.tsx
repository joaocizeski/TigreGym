"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { redefinirSenha } from "../services/authService";

export default function RedefinirSenha() {
  const [token, setToken] = useState("");
  const [senha, setSenha] = useState("");
  const [confirmacao, setConfirmacao] = useState("");
  const [mensagem, setMensagem] = useState("");
  const [erro, setErro] = useState("");
  const [salvando, setSalvando] = useState(false);

  useEffect(() => {
    setToken(new URLSearchParams(window.location.search).get("token") ?? "");
  }, []);

  const salvar = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setErro("");
    if (senha !== confirmacao) { setErro("As senhas não coincidem."); return; }
    setSalvando(true);
    try {
      setMensagem(await redefinirSenha(token, senha));
      setSenha("");
      setConfirmacao("");
    } catch (e) {
      const dados = (e as { response?: { data?: unknown } }).response?.data;
      setErro(typeof dados === "string" ? dados : "Link expirado ou inválido. Solicite outro.");
    } finally {
      setSalvando(false);
    }
  };

  return (
    <main className="flex min-h-screen items-center justify-center bg-[#070707] px-5 py-12 text-white">
      <div className="w-full max-w-md rounded-2xl border border-zinc-800 bg-zinc-950 p-8">
        <p className="text-xs font-black tracking-[3px] text-yellow-400">TIGREGYM</p>
        <h1 className="mt-3 text-3xl font-black">Criar nova senha</h1>
        <p className="mt-3 text-sm text-zinc-400">Escolha uma senha de 8 a 72 caracteres.</p>
        {!mensagem ? (
          <form onSubmit={salvar} className="mt-6 space-y-4">
            <label className="block space-y-2 text-sm"><span>Nova senha</span>
              <input type="password" minLength={8} maxLength={72} required autoComplete="new-password"
                value={senha} onChange={e => setSenha(e.target.value)}
                className="w-full rounded-lg border border-zinc-700 bg-zinc-900 px-4 py-3 outline-none focus:border-yellow-400" />
            </label>
            <label className="block space-y-2 text-sm"><span>Confirmar nova senha</span>
              <input type="password" minLength={8} maxLength={72} required autoComplete="new-password"
                value={confirmacao} onChange={e => setConfirmacao(e.target.value)}
                className="w-full rounded-lg border border-zinc-700 bg-zinc-900 px-4 py-3 outline-none focus:border-yellow-400" />
            </label>
            {erro && <p role="alert" className="text-sm text-red-400">{erro}</p>}
            <button disabled={salvando || !token} className="w-full rounded-lg bg-yellow-400 px-4 py-3 font-bold text-black disabled:opacity-50">
              {salvando ? "Salvando..." : "Redefinir senha"}
            </button>
          </form>
        ) : <p role="status" className="mt-6 rounded-lg border border-green-800 bg-green-950/20 p-4 text-green-300">{mensagem}</p>}
        <Link href="/login" className="mt-6 inline-block text-sm font-semibold text-yellow-400">← Ir para o login</Link>
      </div>
    </main>
  );
}
