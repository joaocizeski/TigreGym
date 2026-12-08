"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { solicitarRecuperacaoSenha } from "../services/authService";

export default function RecuperarSenha() {
  const [tipo, setTipo] = useState<"EMPRESA" | "ALUNO">("EMPRESA");
  const [email, setEmail] = useState("");
  const [mensagem, setMensagem] = useState("");
  const [erro, setErro] = useState("");
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    if (new URLSearchParams(window.location.search).get("tipo") === "ALUNO") {
      setTipo("ALUNO");
    }
  }, []);

  const enviar = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setErro("");
    setMensagem("");
    setEnviando(true);
    try {
      setMensagem(await solicitarRecuperacaoSenha(email.trim(), tipo));
    } catch (e) {
      const dados = (e as { response?: { data?: unknown } }).response?.data;
      setErro(typeof dados === "string" ? dados : "Não foi possível enviar o e-mail. Tente novamente.");
    } finally {
      setEnviando(false);
    }
  };

  const campo = "w-full rounded-lg border border-zinc-700 bg-zinc-900 px-4 py-3 text-white outline-none focus:border-yellow-400";
  return (
    <main className="flex min-h-screen items-center justify-center bg-[#070707] px-5 py-12 text-white">
      <div className="w-full max-w-md rounded-2xl border border-zinc-800 bg-zinc-950 p-8">
        <p className="text-xs font-black tracking-[3px] text-yellow-400">TIGREGYM</p>
        <h1 className="mt-3 text-3xl font-black">Recuperar senha</h1>
        <p className="mt-3 text-sm text-zinc-400">Se a conta existir, enviaremos um link para criar uma nova senha. O link vale 30 minutos.</p>
        <form onSubmit={enviar} className="mt-7 space-y-5">
          <label className="block space-y-2 text-sm font-semibold">
            <span>Tipo de conta</span>
            <select className={campo} value={tipo} onChange={e => setTipo(e.target.value as "EMPRESA" | "ALUNO")}>
              <option value="EMPRESA">Academia (administrador ou funcionário)</option>
              <option value="ALUNO">Aluno</option>
            </select>
          </label>
          <label className="block space-y-2 text-sm font-semibold">
            <span>E-mail cadastrado</span>
            <input type="email" required autoComplete="email" className={campo} value={email}
              onChange={e => setEmail(e.target.value)} placeholder="seuemail@exemplo.com" />
          </label>
          {mensagem && <p role="status" className="rounded-lg border border-green-800 bg-green-950/20 p-4 text-sm text-green-300">{mensagem}</p>}
          {erro && <p role="alert" className="rounded-lg border border-red-800 bg-red-950/20 p-4 text-sm text-red-300">{erro}</p>}
          <button disabled={enviando} className="w-full rounded-lg bg-yellow-400 px-5 py-3 font-bold text-black hover:bg-yellow-300 disabled:opacity-50">
            {enviando ? "Enviando..." : "Enviar link de recuperação"}
          </button>
        </form>
        <Link href="/login" className="mt-6 inline-block text-sm font-semibold text-yellow-400 hover:text-yellow-300">← Voltar para o login</Link>
      </div>
    </main>
  );
}
