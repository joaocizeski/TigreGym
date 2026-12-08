import api from "./api";
import { Treino } from "../types/treino";

export type FichaAluno = Pick<Treino, "id" | "nome" | "objetivo" | "divisoes">;
export interface HistoricoDia { data: string; exerciciosConcluidos: number; }

export async function meusTreinos(): Promise<FichaAluno[]> {
  return (await api.get<FichaAluno[]>("/portal-aluno/treinos")).data;
}

export async function exerciciosConcluidosHoje(): Promise<number[]> {
  return (await api.get<number[]>("/portal-aluno/concluidos")).data;
}

export async function buscarHistorico(): Promise<HistoricoDia[]> {
  return (await api.get<HistoricoDia[]>("/portal-aluno/historico")).data;
}

export async function marcarExercicio(id: number): Promise<void> {
  await api.post("/portal-aluno/exercicios/" + id + "/concluir");
}

export async function desmarcarExercicio(id: number): Promise<void> {
  await api.delete("/portal-aluno/exercicios/" + id + "/concluir");
}
