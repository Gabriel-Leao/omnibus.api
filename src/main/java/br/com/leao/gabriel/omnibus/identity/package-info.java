/**
 * Módulo de identidade: contas e tudo o que é necessário para comprovar quem está atuando.
 *
 * <p>Cobre contas de clientes e colaboradores, cadastro, ativação, autenticação, redefinição de
 * senha e os tokens de verificação correspondentes. O módulo é organizado hexagonalmente: {@code
 * domain} concentra o modelo e os ports, {@code application} os casos de uso e serviços, e {@code
 * adapter} as implementações web, de persistência e de segurança.
 *
 * <p>Outros módulos interagem com {@code identity} apenas por meio dos eventos em {@code
 * identity.event}, exposto como uma interface nomeada.
 */
@org.springframework.modulith.ApplicationModule
package br.com.leao.gabriel.omnibus.identity;
