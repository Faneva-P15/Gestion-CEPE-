--
-- PostgreSQL database dump
--

\restrict QVKxb2DCXpvTPApVaVpYsPZyfsjXmoW8Y0p5C3TnoerrfEwlxVhwtsMWp9GBSLR

-- Dumped from database version 18.6 (Postgres.app)
-- Dumped by pg_dump version 18.6 (Postgres.app)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: ecole; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.ecole (
    numecole character varying(20) NOT NULL,
    design character varying(100) NOT NULL,
    adresse character varying(150)
);


--
-- Name: eleve; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.eleve (
    numeleve character varying(20) NOT NULL,
    numecole character varying(20) NOT NULL,
    nom character varying(50) NOT NULL,
    prenom character varying(50) NOT NULL,
    datenaissance date
);


--
-- Name: matiere; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.matiere (
    nummat character varying(20) NOT NULL,
    designmat character varying(50) NOT NULL,
    coef integer NOT NULL
);


--
-- Name: note; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.note (
    anneescolaire character varying(9) NOT NULL,
    numeleve character varying(20) NOT NULL,
    nummat character varying(20) NOT NULL,
    note numeric(4,2) NOT NULL
);


--
-- Name: utilisateur; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.utilisateur (
    login character varying(50) NOT NULL,
    motdepasse character varying(100) NOT NULL,
    nom character varying(100),
    photo text
);


--
-- Name: ecole ecole_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ecole
    ADD CONSTRAINT ecole_pkey PRIMARY KEY (numecole);


--
-- Name: eleve eleve_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.eleve
    ADD CONSTRAINT eleve_pkey PRIMARY KEY (numeleve);


--
-- Name: matiere matiere_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.matiere
    ADD CONSTRAINT matiere_pkey PRIMARY KEY (nummat);


--
-- Name: note note_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.note
    ADD CONSTRAINT note_pkey PRIMARY KEY (anneescolaire, numeleve, nummat);


--
-- Name: utilisateur utilisateur_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.utilisateur
    ADD CONSTRAINT utilisateur_pkey PRIMARY KEY (login);


--
-- Name: eleve eleve_numecole_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.eleve
    ADD CONSTRAINT eleve_numecole_fkey FOREIGN KEY (numecole) REFERENCES public.ecole(numecole);


--
-- Name: note note_numeleve_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.note
    ADD CONSTRAINT note_numeleve_fkey FOREIGN KEY (numeleve) REFERENCES public.eleve(numeleve);


--
-- Name: note note_nummat_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.note
    ADD CONSTRAINT note_nummat_fkey FOREIGN KEY (nummat) REFERENCES public.matiere(nummat);


--
-- PostgreSQL database dump complete
--

\unrestrict QVKxb2DCXpvTPApVaVpYsPZyfsjXmoW8Y0p5C3TnoerrfEwlxVhwtsMWp9GBSLR

