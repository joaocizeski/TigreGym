"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import { useDispatch, useSelector } from "react-redux";
import { useRouter } from "next/navigation";
import { RootState, store } from "@/app/redux/store";
import { logout } from "@/app/redux/slices/authSlice";
import { FichaAluno, HistoricoDia, meusTreinos, exerciciosConcluidosHoje,
  buscarHistorico, marcarExercicio, desmarcarExercicio } from "@/app/services/portalAlunoService";

export default function PortalAluno() {
  const usuario = useSelector((s: RootState) => s.auth.usuario);
  const router = useRouter();
  const dispatch = useDispatch();
  const [treinos, setTreinos] = useState<FichaAluno[]>([]);
  const [concluidos, setConcluidos] = useState<number[]>([]);
  const [historico, setHistorico] = useState<HistoricoDia[]>([]);
  const [salvando, setSalvando] = useState<number | null>(null);
  const [erro, setErro] = useState("");
  const [carregando, setCarregando] = useState(true);

  useEffect(() => {
    if (!usuario) { router.replace("/login"); return; }
    if (usuario.role !== "ROLE_ALUNO") { router.replace("/home"); return; }
    const token = store.getState().auth.token;
    Promise.all([meusTreinos(), exerciciosConcluidosHoje(), buscarHistorico()])
      .then(([fichas, feitos, dias]) => {
        // Nao atualiza a tela com dados de outra sessao.
        if (store.getState().auth.token !== token) return;
        setTreinos(fichas);
        setConcluidos(feitos);
        setHistorico(dias);
      })
      .catch(() => {
        if (store.getState().auth.token === token) setErro("Não foi possível carregar seus treinos.");
      })
      .finally(() => setCarregando(false));
  }, [usuario, router]);

  const totalExercicios = useMemo(() =>
    treinos.reduce((total, treino) =>
      total + treino.divisoes.reduce((soma, d) => soma + d.exercicios.length, 0), 0), [treinos]);
  const idsVisiveis = useMemo(() => new Set(treinos.flatMap(t =>
    t.divisoes.flatMap(d => d.exercicios.map(e => e.id)))), [treinos]);
  const totalConcluidos = concluidos.filter(id => idsVisiveis.has(id)).length;
  const porcentagem = totalExercicios ? Math.round(totalConcluidos / totalExercicios * 100) : 0;

  const alternarExercicio = async (id: number) => {
    if (salvando !== null) return;
    setSalvando(id);
    setErro("");
    const feito = concluidos.includes(id);
    try {
      if (feito) await desmarcarExercicio(id);
      else await marcarExercicio(id);
      setConcluidos(lista => feito ? lista.filter(item => item !== id) : [...lista, id]);
      setHistorico(await buscarHistorico());
    } catch {
      setErro("Não foi possível atualizar este exercício. Tente novamente.");
    } finally {
      setSalvando(null);
    }
  };

  if (!usuario || usuario.role !== "ROLE_ALUNO") return null;
  return (
    <main className="min-h-screen bg-[#070707] text-white">
      <header className="border-b border-zinc-800 bg-[#090d0f] px-5 py-4">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4">
          <div><p className="text-2xl font-black">Tigre<span className="text-yellow-400">Gym</span></p>
            <p className="text-xs text-zinc-500">Área do aluno</p></div>
          <nav className="flex items-center gap-4 text-sm">
            <Link href="/conta/senha" className="font-semibold text-yellow-400 hover:text-yellow-300">Alterar senha</Link>
            <button type="button" onClick={() => { dispatch(logout()); router.replace("/login"); }}
              className="rounded-lg border border-zinc-700 px-4 py-2 text-zinc-300 hover:border-yellow-400">Sair</button>
          </nav>
        </div>
      </header>

      <div className="mx-auto max-w-6xl space-y-8 px-5 py-10 md:px-8">
        <div>
          <p className="mb-2 text-sm font-bold tracking-[3px] text-yellow-400">SEU TREINO</p>
          <h1 className="text-4xl font-black">Olá, {usuario.nome.split(" ")[0]}!</h1>
          <p className="mt-3 text-zinc-400">Confira seus treinos e marque os exercícios que você já realizou hoje.</p>
        </div>

        {erro && <p role="alert" className="rounded-xl border border-red-900 bg-red-950/20 p-4 text-red-300">{erro}</p>}
        {carregando ? <p className="text-zinc-400">Carregando seus treinos...</p> : (
          <>
            <section className="grid gap-4 sm:grid-cols-3">
              <div className="rounded-xl border border-zinc-800 bg-zinc-950 p-5">
                <p className="text-sm text-zinc-500">Fichas disponíveis</p>
                <p className="mt-2 text-3xl font-black">{treinos.length}</p>
              </div>
              <div className="rounded-xl border border-zinc-800 bg-zinc-950 p-5">
                <p className="text-sm text-zinc-500">Exercícios feitos hoje</p>
                <p className="mt-2 text-3xl font-black text-green-400">{totalConcluidos} / {totalExercicios}</p>
              </div>
              <div className="rounded-xl border border-zinc-800 bg-zinc-950 p-5">
                <p className="text-sm text-zinc-500">Progresso de hoje</p>
                <p className="mt-2 text-3xl font-black text-yellow-400">{porcentagem}%</p>
                <div className="mt-3 h-2 overflow-hidden rounded-full bg-zinc-800">
                  <div className="h-full rounded-full bg-yellow-400 transition-all" style={{ width: porcentagem + "%" }} />
                </div>
              </div>
            </section>

            {treinos.length === 0 && !erro && <section className="rounded-2xl border border-zinc-800 bg-zinc-950 p-8 text-zinc-400">
              Sua academia ainda não atribuiu um treino à sua conta.
            </section>}

            <div className="space-y-7">
              {treinos.map(t => (
                <section key={t.id} className="rounded-2xl border border-zinc-800 bg-zinc-950 p-5 md:p-7">
                  <div className="mb-5">
                    <p className="text-xs font-black tracking-widest text-yellow-400">FICHA DE TREINO</p>
                    <h2 className="mt-2 text-2xl font-black">{t.nome}</h2>
                    <p className="mt-1 text-sm text-zinc-400">{t.objetivo}</p>
                  </div>
                  <div className="space-y-5">
                    {t.divisoes.map(d => (
                      <div key={d.id} className="rounded-xl border border-zinc-800 bg-[#111111] p-4 md:p-5">
                        <h3 className="mb-4 text-lg font-black text-yellow-400">Treino {d.nome}</h3>
                        <div className="space-y-3">
                          {d.exercicios.map(e => {
                            const feito = concluidos.includes(e.id);
                            return <label key={e.id} className={`flex cursor-pointer gap-4 rounded-lg border p-4 transition ${feito
                              ? "border-green-800 bg-green-950/20" : "border-zinc-800 bg-zinc-950 hover:border-zinc-600"}`}>
                              <input type="checkbox" className="mt-1 h-5 w-5 shrink-0 accent-green-500"
                                checked={feito} disabled={salvando !== null}
                                onChange={() => void alternarExercicio(e.id)}
                                aria-label={"Marcar " + e.nomeExercicio + " como concluído"} />
                              <div className="min-w-0 flex-1">
                                <div className="flex flex-wrap items-center justify-between gap-3">
                                  <p className={`font-bold ${feito ? "text-green-300" : "text-white"}`}>{e.nomeExercicio}</p>
                                  {feito && <span className="text-xs font-bold text-green-400">Concluído hoje</span>}
                                </div>
                                <p className="mt-1 text-xs text-zinc-500">{e.grupoMuscular}</p>
                                <div className="mt-3 flex flex-wrap gap-x-5 gap-y-1 text-sm text-zinc-300">
                                  <span>{e.series} séries</span>
                                  <span>{e.repeticoes} {e.tipoExecucao === "MINUTOS" ? "minutos" :
                                    e.tipoExecucao === "SEGUNDOS" ? "segundos" :
                                    e.tipoExecucao === "LIVRE" ? "" : "repetições"}</span>
                                  <span>{e.descansoSegundos}s de descanso</span>
                                  {e.carga && <span>Carga: {e.carga}</span>}
                                </div>
                                {e.observacao && <p className="mt-2 text-sm text-zinc-400">{e.observacao}</p>}
                              </div>
                            </label>;
                          })}
                        </div>
                      </div>
                    ))}
                  </div>
                </section>
              ))}
            </div>

            <section className="rounded-2xl border border-zinc-800 bg-zinc-950 p-6">
              <h2 className="text-xl font-black">Seu histórico</h2>
              <p className="mt-2 text-sm text-zinc-400">Exercícios marcados em dias anteriores e hoje.</p>
              {historico.length === 0 ? <p className="mt-5 text-sm text-zinc-500">Você ainda não registrou exercícios.</p> : (
                <div className="mt-5 divide-y divide-zinc-800">
                  {historico.slice(0, 30).map(d => (
                    <div key={d.data} className="flex justify-between gap-3 py-3 text-sm">
                      <span>{new Date(d.data + "T12:00:00").toLocaleDateString("pt-BR")}</span>
                      <span className="font-bold text-yellow-400">{d.exerciciosConcluidos} exercício(s)</span>
                    </div>
                  ))}
                </div>
              )}
            </section>
          </>
        )}
      </div>
    </main>
  );
}
