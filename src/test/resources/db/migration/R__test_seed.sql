-- Cria a tabela-fonte que será "descoberta" pelo job (apenas nos testes)
create table if not exists public.customers(
  id serial primary key,
  full_name text,
  email text,
  phone text
);

-- Limpa e reseta o autoincrement para garantir previsibilidade
truncate table public.customers restart identity;

-- Seed dos dados de teste
insert into public.customers(full_name,email,phone) values
('Fernandinho beiramar','fernandinho@example.com','+55-11-99999-0000'),
('Pearl Jam','jam@example.com','+55-74-98888-1111');
