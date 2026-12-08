import { LoginResponse } from "../types/auth";
import { Usuario } from "../types/usuario";
import api from "./api";

// Aluno e funcionario usam a mesma API, mas endpoints de login distintos.
export async function loginBack(
  email: string,
  senha: string,
  tipo: "EMPRESA" | "ALUNO" = "EMPRESA"
): Promise<LoginResponse> {
  const endpoint = tipo === "ALUNO" ? "/auth/login/aluno" : "/auth/login";
  const resposta = await api.post<LoginResponse>(endpoint, { email, senha });
  return resposta.data;
}

export async function buscarMinhaConta(): Promise<Usuario> {
  const resposta = await api.get<Usuario>("/auth/me");
  return resposta.data;
}

export async function solicitarRecuperacaoSenha(email: string, tipo: "EMPRESA" | "ALUNO"): Promise<string> {
  const resposta = await api.post<string>("/auth/recuperar-senha", { email, tipo });
  return resposta.data;
}

export async function redefinirSenha(token: string, novaSenha: string): Promise<string> {
  const resposta = await api.post<string>("/auth/redefinir-senha", { token, novaSenha });
  return resposta.data;
}

export async function alterarMinhaSenha(senhaAtual: string, novaSenha: string): Promise<string> {
  const resposta = await api.put<string>("/auth/alterar-senha", { senhaAtual, novaSenha });
  return resposta.data;
}
