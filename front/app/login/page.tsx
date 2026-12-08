"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useRef, useState } from "react";
import { useDispatch } from "react-redux";
import { buscarMinhaConta, loginBack } from "../services/authService";
import { login, logout, setToken } from "../redux/slices/authSlice";
import { store } from "../redux/store";

type TipoAcesso = "EMPRESA" | "ALUNO";

export default function Login() {
  const router = useRouter();
  const dispatch = useDispatch();
  const tentativaLogin = useRef(0);
  const [tipo, setTipo] = useState<TipoAcesso>("EMPRESA");
  const [erro, setErro] = useState("");
  const [entrando, setEntrando] = useState(false);

  const escolherTipo = (valor: TipoAcesso) => {
    tentativaLogin.current++;
    dispatch(logout());
    setEntrando(false);
    setErro("");
    setTipo(valor);
  };

  const handleLogin = async (formData: FormData) => {
    const tentativaAtual = ++tentativaLogin.current;
    setEntrando(true);
    setErro("");
    try {
      const email = formData.get("email")?.toString().trim() ?? "";
      const senha = formData.get("senha")?.toString() ?? "";
      const resultado = await loginBack(email, senha, tipo);

      if (tentativaAtual !== tentativaLogin.current) return;
      dispatch(setToken(resultado.token));

      const usuario = await buscarMinhaConta();
      if (tentativaAtual !== tentativaLogin.current ||
          store.getState().auth.token !== resultado.token) return;

      if ((tipo === "ALUNO") !== (usuario.role === "ROLE_ALUNO")) {
        throw new Error("O tipo de acesso não corresponde à sua conta.");
      }

      dispatch(login({ token: resultado.token, usuario }));
      router.replace(tipo === "ALUNO" ? "/portal/aluno" : "/home");
    } catch {
      if (tentativaAtual !== tentativaLogin.current) return;
      dispatch(logout());
      setErro("Não foi possível entrar. Verifique o e-mail, a senha e o tipo de acesso.");
    } finally {
      if (tentativaAtual === tentativaLogin.current) setEntrando(false);
    }
  };

  return (
    <main className="min-h-screen bg-[#070707] text-white">
      <div className="grid min-h-screen lg:grid-cols-[1.05fr_1fr]">
        <section className="relative hidden overflow-hidden border-r border-zinc-900 lg:flex lg:items-center">
          <div className="absolute -left-36 -top-36 h-96 w-96 rounded-full border border-[#F5C518]/30" />
          <div className="absolute -bottom-48 right-10 h-[520px] w-[520px] rounded-full border border-[#F5C518]/20" />
          <div className="relative z-10 max-w-xl px-16">
            <p className="mb-5 text-sm font-bold tracking-[4px] text-yellow-400">SUA ACADEMIA, CONECTADA</p>
            <h1 className="text-6xl font-black">
              Tigre<span className="text-[#F5C518]">Gym</span>
            </h1>
            <p className="mt-6 max-w-md text-2xl leading-relaxed text-zinc-300">
              Gestão para academias. Treinos e acompanhamento para alunos.
            </p>
          </div>
        </section>

        <section className="flex items-center justify-center px-6 py-12">
          <div className="w-full max-w-md rounded-2xl border border-zinc-800 bg-[#0d1215] p-8 shadow-2xl shadow-black/40">
            <p className="mb-2 text-xs font-black tracking-[3px] text-yellow-400">TIGREGYM</p>
            <h2 className="text-3xl font-black">Acesse sua conta</h2>
            <p className="mt-2 text-sm text-zinc-400">
              Escolha como deseja entrar.
            </p>

            <div className="mt-6 grid grid-cols-2 rounded-xl border border-zinc-800 bg-zinc-950 p-1" role="group" aria-label="Tipo de acesso">
              {([["EMPRESA", "Academia"], ["ALUNO", "Aluno"]] as const).map(([valor, titulo]) => (
                <button key={valor} type="button" onClick={() => escolherTipo(valor)}
                  aria-pressed={tipo === valor}
                  className={`rounded-lg px-4 py-3 text-sm font-bold transition ${tipo === valor
                    ? "bg-[#F5C518] text-black" : "text-zinc-400 hover:text-white"}`}>
                  {titulo}
                </button>
              ))}
            </div>

            <p className="mt-4 text-sm text-zinc-400">
              {tipo === "ALUNO"
                ? "Entre com o e-mail e a senha cadastrados pela sua academia."
                : "Acesso para administradores e funcionários da academia."}
            </p>

            <form action={handleLogin} className="mt-6 space-y-5">
              <label className="block space-y-2 text-sm font-semibold text-zinc-300">
                <span>E-mail</span>
                <input name="email" type="email" required autoComplete="email"
                  placeholder="seuemail@exemplo.com"
                  className="w-full rounded-lg border border-zinc-700 bg-[#11181c] px-4 py-3 text-white outline-none focus:border-[#F5C518]" />
              </label>
              <label className="block space-y-2 text-sm font-semibold text-zinc-300">
                <span>Senha</span>
                <input name="senha" type="password" required autoComplete="current-password"
                  placeholder="Digite sua senha"
                  className="w-full rounded-lg border border-zinc-700 bg-[#11181c] px-4 py-3 text-white outline-none focus:border-[#F5C518]" />
              </label>

              {erro && <p role="alert" className="rounded-lg border border-red-900 bg-red-950/20 p-3 text-sm text-red-300">{erro}</p>}

              <div className="text-right">
                <Link href={"/recuperar-senha?tipo=" + tipo} className="text-sm font-semibold text-yellow-400 hover:text-yellow-300">
                  Esqueceu a senha?
                </Link>
              </div>

              <button type="submit" disabled={entrando}
                className="w-full rounded-lg bg-[#F5C518] px-5 py-3 font-bold text-black transition hover:bg-yellow-300 disabled:opacity-60">
                {entrando ? "Entrando..." : tipo === "ALUNO" ? "Entrar como aluno" : "Entrar na academia"}
              </button>
            </form>
            {tipo === "ALUNO" && <p className="mt-6 text-center text-xs text-zinc-500">Ainda não tem senha? Peça à sua academia para ativar seu acesso.</p>}
          </div>
        </section>
      </div>
    </main>
  );
}
